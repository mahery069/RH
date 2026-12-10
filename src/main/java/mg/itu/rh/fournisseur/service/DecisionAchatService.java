package mg.itu.rh.fournisseur.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.achat.model.BonCommande;
import mg.itu.rh.achat.service.BonCommandeService;
import mg.itu.rh.achat.service.RolesAchat;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.fournisseur.dto.Proposition;
import mg.itu.rh.fournisseur.dto.ResultatOffre;
import mg.itu.rh.fournisseur.model.*;
import mg.itu.rh.fournisseur.port.DemandeAchatQueryPort;
import mg.itu.rh.fournisseur.repository.*;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.UtilisateurCourant;
import mg.itu.rh.socle.port.BudgetPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Circuit : Achat propose -> Finance donne son avis budgétaire -> DG décide (médiateur final). */
@Service
@RequiredArgsConstructor
public class DecisionAchatService {

    public record ResultatDecision(PropositionChoix proposition, Long idBonCommande) {}

    private final ConsultationRepository consultationRepo;
    private final PropositionChoixRepository choixRepo;
    private final ProformaRepository proformaRepo;
    private final PropositionService propositionService;
    private final ProformaService proformaService;
    private final BonCommandeService bonCommandeService;
    private final DemandeAchatQueryPort daPort;
    private final BudgetPort budget;
    private final UtilisateurCourant user;
    private final JournalService journal;

    // ---------- 1. Achat ----------
    @Transactional
    public PropositionChoix proposer(Long idConsultation) {
        RolesAchat.exiger(user, RolesAchat.ACHAT, "Seul le service achat peut soumettre une proposition.");
        Consultation c = consultationRepo.findById(idConsultation)
                .orElseThrow(() -> new RegleMetierException("Consultation introuvable."));
        if (c.getStatut() != StatutConsultation.OUVERTE) {
            throw new RegleMetierException("La consultation n'est pas ouverte.");
        }
        if (choixRepo.existsByConsultationIdAndStatutIn(idConsultation,
                List.of(StatutProposition.PROPOSEE, StatutProposition.AVIS_FINANCE_DONNE, StatutProposition.EN_ATTENTE))) {
            throw new RegleMetierException("Une proposition est déjà en cours pour cette consultation.");
        }

        Proposition prop = propositionService.proposer(idConsultation); // refuse si < 3 offres
        ResultatOffre reco = prop.classement().stream().filter(ResultatOffre::recommande)
                .findFirst().orElseThrow();
        int maxPaiement = prop.classement().stream()
                .mapToInt(r -> r.offre().delaiPaiementJ()).max().orElse(0);

        PropositionChoix pc = new PropositionChoix();
        pc.setConsultation(c);
        pc.setIdProformaPropose(reco.offre().idProforma());
        pc.setModeDecision(prop.mode().name());
        pc.setScore(reco.score());
        pc.setExplication(prop.explication());
        pc.setAvantages(avantages(reco, maxPaiement));
        pc.setInconvenients(inconvenients(reco, maxPaiement));
        pc.setEcartPrixPct(reco.ecartPrixVsMoyennePct());
        pc.setEcartDelaiLivraisonJ(reco.ecartLivraisonVsPlusRapideJ());
        pc.setEcartDelaiPaiementJ(reco.offre().delaiPaiementJ() - maxPaiement);
        pc.setIdProposePar(user.getId());
        pc = choixRepo.save(pc);

        journal.enregistrer("PROPOSITION", pc.getId(), "PROPOSITION", null, "PROPOSEE",
                "Mode " + pc.getModeDecision() + ", pro-forma " + pc.getIdProformaPropose());
        return pc;
    }

    // ---------- 2. Finance ----------
    @Transactional
    public PropositionChoix avisFinance(Long idProposition, boolean favorable, String commentaire) {
        RolesAchat.exiger(user, RolesAchat.FINANCE, "Seule la Finance peut donner l'avis budgétaire.");
        PropositionChoix pc = charger(idProposition);
        if (pc.getStatut() != StatutProposition.PROPOSEE) {
            throw new RegleMetierException("L'avis de la Finance a déjà été donné ou la proposition est close.");
        }
        if (pc.getIdProposePar() != null && pc.getIdProposePar().equals(user.getId())) {
            throw new RegleMetierException("Le créateur de la proposition ne peut pas donner l'avis Finance.");
        }
        if (!favorable && (commentaire == null || commentaire.isBlank())) {
            throw new RegleMetierException("Un avis défavorable exige un commentaire.");
        }
        Proforma p = proformaRepo.findById(pc.getIdProformaPropose())
                .orElseThrow(() -> new RegleMetierException("Pro-forma proposé introuvable."));
        boolean ok = budgetSuffisant(pc.getConsultation(), p.montantTtc());

        pc.setBudgetSuffisant(ok);
        pc.setAvisFinanceFavorable(favorable);
        pc.setAvisFinance((ok ? "Budget disponible. " : "BUDGET INSUFFISANT. ")
                + (commentaire == null ? "" : commentaire));
        pc.setIdAvisFinancePar(user.getId());
        pc.setStatut(StatutProposition.AVIS_FINANCE_DONNE);
        journal.enregistrer("PROPOSITION", idProposition, "AVIS_FINANCE", "PROPOSEE", "AVIS_FINANCE_DONNE",
                pc.getAvisFinance());
        return choixRepo.save(pc);
    }

    // ---------- 3. Direction générale ----------
    @Transactional
    public ResultatDecision decider(Long idProposition, DecisionDg decision,
                                    Long idProformaChoisi, String motif) {
        RolesAchat.exiger(user, RolesAchat.DG, "Seule la Direction générale peut décider.");
        PropositionChoix pc = charger(idProposition);
        if (decision == null) throw new RegleMetierException("La décision est obligatoire.");
        if (pc.getStatut() != StatutProposition.AVIS_FINANCE_DONNE && pc.getStatut() != StatutProposition.EN_ATTENTE) {
            throw new RegleMetierException("La Finance doit donner son avis avant la décision de la DG.");
        }
        if (pc.getIdProposePar() != null && pc.getIdProposePar().equals(user.getId())) {
            throw new RegleMetierException("Le créateur de la proposition ne peut pas la décider.");
        }
        Consultation c = pc.getConsultation();
        String ancien = pc.getStatut().name();

        // « Pas maintenant » : mise en attente, même si le demandeur dit urgent.
        if (decision == DecisionDg.PAS_MAINTENANT) {
            exigerMotif(motif, "Un motif est obligatoire pour « pas maintenant ».");
            pc.setDecisionDg(decision);
            pc.setMotifDg(motif);
            pc.setIdDecidePar(user.getId());
            pc.setStatut(StatutProposition.EN_ATTENTE);
            c.setStatut(StatutConsultation.EN_ATTENTE);
            journal.enregistrer("PROPOSITION", idProposition, "PAS_MAINTENANT", ancien, "EN_ATTENTE", motif);
            return new ResultatDecision(choixRepo.save(pc), null);
        }

        Long idChoisi = idProformaChoisi != null ? idProformaChoisi : pc.getIdProformaPropose();
        if (!idChoisi.equals(pc.getIdProformaPropose())) {
            exigerMotif(motif, "Un motif est obligatoire quand la DG choisit une autre offre que la proposition.");
        }
        Proforma choisi = proformaRepo.findById(idChoisi)
                .orElseThrow(() -> new RegleMetierException("Pro-forma choisi introuvable."));
        if (!choisi.getConsultation().getId().equals(c.getId())) {
            throw new RegleMetierException("Ce pro-forma n'appartient pas à cette consultation.");
        }

        BigDecimal ttc = choisi.montantTtc();
        boolean ok = budgetSuffisant(c, ttc);
        boolean force = false;
        if (!ok) {
            if (decision != DecisionDg.URGENT) {
                throw new RegleMetierException("Budget insuffisant : seule la décision URGENT de la DG permet de passer outre.");
            }
            exigerMotif(motif, "Un motif est obligatoire pour forcer l'engagement malgré un budget insuffisant.");
            force = true;
        }

        proformaService.retenir(idChoisi);              // refuse un pro-forma expiré
        c.setStatut(StatutConsultation.ATTRIBUEE);
        if (ok) {
            budget.reserverBudget(centreCout(c), LocalDate.now().getYear(), ttc);
        }
        BonCommande bc = bonCommandeService.creerDepuisProforma(idChoisi);

        pc.setIdProformaChoisi(idChoisi);
        pc.setDecisionDg(decision);
        pc.setUrgenceDg(decision == DecisionDg.URGENT);
        pc.setMotifDg(motif);
        pc.setIdDecidePar(user.getId());
        pc.setStatut(StatutProposition.DECIDEE);
        choixRepo.save(pc);

        journal.enregistrer("PROPOSITION", idProposition,
                force ? "FORCE_PAR_DG" : "DECISION_DG", ancien, "DECIDEE",
                (force ? "Forcé par DG malgré budget insuffisant. " : "") + (motif == null ? "" : motif));
        return new ResultatDecision(pc, bc.getId());
    }

    // ---------- outils ----------
    private PropositionChoix charger(Long id) {
        return choixRepo.findById(id).orElseThrow(() -> new RegleMetierException("Proposition introuvable."));
    }

    private Long centreCout(Consultation c) {
        Long id = daPort.trouverApprouvee(c.getIdDa())
                .orElseThrow(() -> new RegleMetierException("La demande d'achat n'est plus disponible.")).idCentreCout();
        if (id == null) throw new RegleMetierException("La demande d'achat n'a pas de centre de coût.");
        return id;
    }

    private boolean budgetSuffisant(Consultation c, BigDecimal montantTtc) {
        return budget.verifierDisponibilite(centreCout(c), LocalDate.now().getYear(), montantTtc);
    }

    private void exigerMotif(String motif, String message) {
        if (motif == null || motif.isBlank()) throw new RegleMetierException(message);
    }

    private String avantages(ResultatOffre r, int maxPaiement) {
        List<String> l = new ArrayList<>();
        if (r.ecartPrixVsMoinsCherAr().signum() == 0) l.add("Prix le plus bas");
        if (r.ecartLivraisonVsPlusRapideJ() == 0) l.add("Livraison la plus rapide");
        if (maxPaiement > 0 && r.offre().delaiPaiementJ() == maxPaiement) {
            l.add("Paiement le plus tardif (" + maxPaiement + " j)");
        }
        return String.join(" ; ", l);
    }

    private String inconvenients(ResultatOffre r, int maxPaiement) {
        List<String> l = new ArrayList<>();
        if (r.ecartPrixVsMoinsCherAr().signum() > 0) {
            l.add("Plus cher de " + r.ecartPrixVsMoinsCherAr().stripTrailingZeros().toPlainString()
                    + " Ar que l'offre la moins chère");
        }
        if (r.ecartLivraisonVsPlusRapideJ() > 0) {
            l.add("Livre " + r.ecartLivraisonVsPlusRapideJ() + " jour(s) après la plus rapide");
        }
        if (r.offre().delaiPaiementJ() < maxPaiement) {
            l.add("Paiement à " + r.offre().delaiPaiementJ() + " j au lieu de " + maxPaiement + " j");
        }
        return String.join(" ; ", l);
    }
}
