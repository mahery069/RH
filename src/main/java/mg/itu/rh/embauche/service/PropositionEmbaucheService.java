package mg.itu.rh.embauche.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.besoin.model.DemandeRecrutement;
import mg.itu.rh.besoin.model.Poste;
import mg.itu.rh.besoin.model.StatutDemande;
import mg.itu.rh.besoin.repository.DemandeRecrutementRepository;
import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.embauche.dto.PropositionFilter;
import mg.itu.rh.embauche.dto.PropositionForm;
import mg.itu.rh.embauche.model.*;
import mg.itu.rh.embauche.port.CandidatureInfo;
import mg.itu.rh.embauche.port.RecrutementPort;
import mg.itu.rh.embauche.repository.PropositionEmbaucheRepository;
import mg.itu.rh.embauche.spec.PropositionSpecs;
import mg.itu.rh.socle.EmailService;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.NotificationService;
import mg.itu.rh.socle.ParametreService;
import mg.itu.rh.socle.model.Utilisateur;
import mg.itu.rh.socle.repository.UtilisateurRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Workflow de la proposition d'embauche : BROUILLON -> ENVOYEE -> ACCEPTEE |
 * REFUSEE | EXPIREE.
 * Chaque transition verifie le role, change le statut, journalise et notifie
 * dans une seule transaction.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class PropositionEmbaucheService {

    private static final String PARAM_DELAI = "DELAI_REPONSE_PROPOSITION_JOURS";
    private static final Set<StatutPropositionEnum> ACTIVES = EnumSet.of(StatutPropositionEnum.BROUILLON,
            StatutPropositionEnum.ENVOYEE, StatutPropositionEnum.ACCEPTEE);

    private final PropositionEmbaucheRepository repo;
    private final ConditionEmbaucheService conditions;
    private final DemandeRecrutementRepository demandeRepo;
    private final UtilisateurRepository utilisateurRepo;
    private final RecrutementPort recrutement;
    private final ParametreService parametres;
    private final JournalService journal;
    private final NotificationService notifications;
    private final AccessGuard guard;
    private final EmailService emails;

    // ------------------------------------------------------------ lecture

    // @Transactional(readOnly = true)
    public Page<PropositionEmbauche> search(PropositionFilter f, Pageable pageable) {
        return repo.findAll(PropositionSpecs.filtre(f), pageable);
    }

    public PropositionEmbauche getById(Long id) {
        return repo.findById(id).orElseThrow(() -> new RegleMetierException("Proposition introuvable : " + id));
    }

    /**
     * Candidatures RETENUE qui n'ont pas encore de proposition vivante (a traiter
     * par la RH).
     */
    // @Transactional(readOnly = true)
    public List<CandidatureInfo> candidaturesSansProposition() {
        return recrutement.listerCandidaturesRetenues().stream()
                .filter(c -> !repo.existsByIdCandidatureAndStatutIn(c.idCandidature(), ACTIVES))
                .toList();
    }

    public CandidatureInfo candidature(Long idCandidature) {
        return recrutement.trouverCandidature(idCandidature)
                .orElseThrow(() -> new RegleMetierException("Candidature introuvable : " + idCandidature));
    }

    /** F1 : formulaire pre-rempli depuis la candidature, le poste et la demande. */
    public PropositionForm formulairePreRempli(Long idCandidature) {
        CandidatureInfo c = candidature(idCandidature);
        DemandeRecrutement d = demande(c);
        Poste poste = d.getPoste();

        PropositionForm f = new PropositionForm();
        f.setIdCandidature(idCandidature);
        f.setSalairePropose(salaireSuggere(d, poste));
        f.setHoraires("Lundi au vendredi, 8h00 - 17h00");
        f.setLieuTravail(poste.getDepartement().getNom());
        LocalDate debut = d.getDateSouhaitee() != null && d.getDateSouhaitee().isAfter(LocalDate.now())
                ? d.getDateSouhaitee()
                : LocalDate.now().plusDays(15);
        f.setDateDebutPrevue(debut);
        f.setTypeContrat(TypeContrat.CE);
        f.setDateLimiteReponse(dateLimiteParDefaut(debut));
        return f;
    }

    @Transactional(readOnly = true)
    public DemandeRecrutement demande(CandidatureInfo c) {
        if (c.idDemande() == null) {
            throw new RegleMetierException("La candidature n'est rattachee a aucune demande de recrutement");
        }
        return demandeRepo.findById(c.idDemande())
                .orElseThrow(() -> new RegleMetierException("Demande introuvable : " + c.idDemande()));
    }

    // ------------------------------------------------------------ F1 creation /
    // modification

    public PropositionEmbauche creerDepuisCandidature(PropositionForm f, Long idPrecedente) {
        guard.requireRole("RH");
        CandidatureInfo c = candidature(f.getIdCandidature());
        if (!c.isRetenue()) {
            throw new RegleMetierException("Une proposition n'est possible que pour une candidature RETENUE (M3-RG01)");
        }
        if (repo.existsByIdCandidatureAndStatutIn(c.idCandidature(), ACTIVES)) {
            throw new RegleMetierException("Cette candidature a deja une proposition en cours");
        }
        DemandeRecrutement d = demande(c);
        if (d.getStatut() != StatutDemande.LANCEE) {
            throw new RegleMetierException("La demande " + d.getReference() + " n'est pas au statut LANCEE");
        }
        controlerEffectifRestant(d);
        validerDates(f);

        PropositionEmbauche p = new PropositionEmbauche();
        p.setReference(String.format("PROP-%d-%04d", Year.now().getValue(), repo.prochainNumeroReference()));
        p.setIdCandidature(c.idCandidature());
        p.setIdCandidat(c.idCandidat());
        p.setIdOffre(c.idOffre());
        p.setDemande(d);
        p.setPoste(d.getPoste());
        p.setNomCandidat(c.nomComplet());
        appliquer(p, f);
        p.setStatut(StatutPropositionEnum.BROUILLON);
        if (idPrecedente != null) {
            p.setPrecedente(getById(idPrecedente));
        }
        for (ConditionEmbauche ce : conditions.getActives()) {
            ReponseCondition r = new ReponseCondition();
            r.setProposition(p);
            r.setCondition(ce);
            r.setLibelle(ce.getLibelle());
            r.setObligatoire(ce.isObligatoire());
            p.getReponses().add(r);
        }
        repo.save(p);
        journal.enregistrer("PROPOSITION", p.getId(), "CREER", null, p.getStatut().name(),
                p.getReference() + " pour " + p.getNomCandidat());
        return p;
    }

    public PropositionEmbauche modifier(Long id, PropositionForm f) {
        guard.requireRole("RH");
        PropositionEmbauche p = getById(id);
        exigerStatut(p, StatutPropositionEnum.BROUILLON, "modifiee");
        validerDates(f);
        appliquer(p, f);
        journal.enregistrer("PROPOSITION", p.getId(), "MODIFIER", p.getStatut().name(), p.getStatut().name(), null);
        return repo.save(p);
    }

    /**
     * Un brouillon jamais envoye peut etre supprime (aucune trace cote candidat).
     */
    public void supprimerBrouillon(Long id) {
        guard.requireRole("RH");
        PropositionEmbauche p = getById(id);
        exigerStatut(p, StatutPropositionEnum.BROUILLON, "supprimee");
        journal.enregistrer("PROPOSITION", p.getId(), "SUPPRIMER", p.getStatut().name(), null, p.getReference());
        repo.delete(p);
    }

    // ------------------------------------------------------------ envoi

    public PropositionEmbauche envoyer(Long id) {
        guard.requireRole("RH");
        PropositionEmbauche p = getById(id);
        exigerStatut(p, StatutPropositionEnum.BROUILLON, "envoyee");
        controlerContenu(p);
        verifierBudget(p);
        if (p.getDateLimiteReponse().isBefore(LocalDate.now())) {
            throw new RegleMetierException("La date limite de reponse est deja passee");
        }
        controlerEffectifRestant(p.getDemande());

        changerStatut(p, StatutPropositionEnum.ENVOYEE, "ENVOYER",
                "Reponse attendue avant le " + p.getDateLimiteReponse());
        p.setDateEnvoi(LocalDateTime.now());
        recrutement.marquerPropositionEnvoyee(p.getIdCandidature());
        notifierCandidat(p, "Vous avez recu une proposition d'embauche (" + p.getPoste().getIntitule()
                + "), reponse attendue avant le " + p.getDateLimiteReponse());
        envoyerEmailCandidat(p, "Proposition d'embauche " + p.getReference() + " - " + intitulePoste(p),
                "Bonjour " + p.getNomCandidat() + ",\n\n"
                        + "Nous avons le plaisir de vous proposer le poste de " + intitulePoste(p) + ".\n\n"
                        + "Type de contrat : " + p.getTypeContrat() + "\n"
                        + "Salaire propose : " + p.getSalairePropose() + " Ar\n"
                        + "Lieu de travail : " + p.getLieuTravail() + "\n"
                        + "Horaires : " + p.getHoraires() + "\n"
                        + "Date de debut prevue : " + p.getDateDebutPrevue() + "\n\n"
                        + "Merci de nous faire part de votre reponse avant le " + p.getDateLimiteReponse() + ".\n\n"
                        + "Cordialement,\nLe service des Ressources Humaines");
        return p;
    }

    // ------------------------------------------------------------ M3-RG04
    // expiration

    /**
     * M3-RG04 : appelee chaque nuit par PropositionExpirationJob et a l'ouverture
     * de la liste.
     */
    public int expirerPropositionsEnRetard() {
        List<PropositionEmbauche> echues = repo.findByStatutAndDateLimiteReponseBefore(StatutPropositionEnum.ENVOYEE,
                LocalDate.now());
        for (PropositionEmbauche p : echues) {
            changerStatut(p, StatutPropositionEnum.EXPIREE, "EXPIRER",
                    "Sans reponse a la date limite du " + p.getDateLimiteReponse());
            recrutement.marquerRefusee(p.getIdCandidature(), "Proposition expiree");
            notifications.notifierRole("RH", "Proposition " + p.getReference() + " expiree ("
                    + p.getNomCandidat() + ") : proposer au candidat suivant ?", lien(p));
            envoyerEmailCandidat(p, "Proposition d'embauche " + p.getReference() + " expiree",
                    "Bonjour " + p.getNomCandidat() + ",\n\n"
                            + "Sans reponse de votre part au " + p.getDateLimiteReponse()
                            + ", la proposition d'embauche "
                            + p.getReference() + " (" + intitulePoste(p) + ") a expire.\n\n"
                            + "Cordialement,\nLe service des Ressources Humaines");
        }
        return echues.size();
    }

    // ------------------------------------------------------------ F6 liste
    // d'attente

    /**
     * Retient le candidat suivant de la liste d'attente et renvoie sa candidature
     * pour une nouvelle proposition.
     */
    public CandidatureInfo retenirSuivant(Long idProposition) {
        guard.requireRole("RH");
        PropositionEmbauche p = getById(idProposition);
        if (!p.getStatut().isEchec()) {
            throw new RegleMetierException("Seule une proposition refusee ou expiree permet de passer au suivant");
        }
        if (repo.exists((r, q, cb) -> cb.equal(r.get("precedente").get("id"), idProposition))) {
            throw new RegleMetierException("Une proposition a deja ete faite au candidat suivant");
        }
        if (p.getIdOffre() == null) {
            throw new RegleMetierException("Cette proposition n'est rattachee a aucune offre");
        }
        controlerEffectifRestant(p.getDemande());
        CandidatureInfo suivant = recrutement.retenirSuivantEnAttente(p.getIdOffre())
                .orElseThrow(() -> new RegleMetierException("La liste d'attente de l'offre est epuisee"));
        journal.enregistrer("PROPOSITION", p.getId(), "CANDIDAT_SUIVANT", null, null,
                "Candidature " + suivant.idCandidature() + " retenue : " + suivant.nomComplet());
        return suivant;
    }

    // ------------------------------------------------------------ regles

    /**
     * M3-RG03 : le salaire ne peut pas depasser le budget valide dans la demande.
     */
    public void verifierBudget(PropositionEmbauche p) {
        BigDecimal budget = p.getDemande().getBudgetPropose();
        if (p.getSalairePropose().compareTo(budget) > 0) {
            throw new RegleMetierException("Salaire propose (" + p.getSalairePropose() + ") superieur au budget "
                    + "valide dans la demande " + p.getDemande().getReference() + " (" + budget + ") : "
                    + "reduire le salaire ou faire revalider le budget par la Finance (M3-RG03)");
        }
    }

    /** M3-RG02 */
    void controlerContenu(PropositionEmbauche p) {
        if (p.getSalairePropose() == null || blanc(p.getHoraires()) || blanc(p.getLieuTravail())
                || p.getDateDebutPrevue() == null) {
            throw new RegleMetierException(
                    "Salaire, horaires, lieu de travail et date de debut sont obligatoires (M3-RG02)");
        }
    }

    /** On ne propose pas plus de postes que l'effectif demande. */
    void controlerEffectifRestant(DemandeRecrutement d) {
        long acceptees = repo.countByDemandeIdAndStatut(d.getId(), StatutPropositionEnum.ACCEPTEE);
        if (acceptees >= d.getEffectifDemande()) {
            throw new RegleMetierException("L'effectif de la demande " + d.getReference() + " est deja atteint ("
                    + acceptees + " / " + d.getEffectifDemande() + ")");
        }
    }

    private void validerDates(PropositionForm f) {
        LocalDate aujourdhui = LocalDate.now();
        if (!f.getDateDebutPrevue().isAfter(aujourdhui)) {
            throw new RegleMetierException("La date de debut doit etre dans le futur");
        }
        if (f.getDateLimiteReponse().isBefore(aujourdhui)) {
            throw new RegleMetierException("La date limite de reponse ne peut pas etre dans le passe");
        }
        if (f.getDateLimiteReponse().isAfter(f.getDateDebutPrevue())) {
            throw new RegleMetierException("La date limite de reponse doit preceder la date de debut");
        }
    }

    private void appliquer(PropositionEmbauche p, PropositionForm f) {
        p.setSalairePropose(f.getSalairePropose());
        p.setHoraires(f.getHoraires().trim());
        p.setLieuTravail(f.getLieuTravail().trim());
        p.setDateDebutPrevue(f.getDateDebutPrevue());
        p.setTypeContrat(f.getTypeContrat() == null ? TypeContrat.CE : f.getTypeContrat());
        p.setDateLimiteReponse(f.getDateLimiteReponse());
    }

    private BigDecimal salaireSuggere(DemandeRecrutement d, Poste poste) {
        BigDecimal budget = d.getBudgetPropose();
        if (poste.getSalaireMax() != null && poste.getSalaireMax().compareTo(budget) < 0) {
            return poste.getSalaireMax();
        }
        return budget;
    }

    private LocalDate dateLimiteParDefaut(LocalDate debut) {
        LocalDate limite = LocalDate.now().plusDays(parametres.getInt(PARAM_DELAI, 7));
        return limite.isAfter(debut) ? debut : limite;
    }

    void exigerStatut(PropositionEmbauche p, StatutPropositionEnum attendu, String action) {
        if (p.getStatut() != attendu) {
            throw new RegleMetierException("Une proposition au statut " + p.getStatut() + " ne peut pas etre "
                    + action + " (statut requis : " + attendu + ")");
        }
    }

    void changerStatut(PropositionEmbauche p, StatutPropositionEnum nouveau, String action, String commentaire) {
        StatutPropositionEnum ancien = p.getStatut();
        p.setStatut(nouveau);
        repo.save(p);
        journal.enregistrer("PROPOSITION", p.getId(), action, ancien.name(), nouveau.name(), commentaire);
    }

    /**
     * Le candidat n'est notifie que s'il a un compte (module 0 :
     * utilisateur.id_candidat).
     */
    private void notifierCandidat(PropositionEmbauche p, String message) {
        Long idCandidat = p.getIdCandidat();
        for (Utilisateur u : utilisateurRepo.findAll((r, q, cb) -> cb.equal(r.get("idCandidat"), idCandidat))) {
            notifications.notifier(u.getId(), message, null);
        }
    }

    /** Envoie un vrai e-mail a l'adresse saisie dans la candidature (module 2). */
    void envoyerEmailCandidat(PropositionEmbauche p, String sujet, String contenu) {
        recrutement.trouverCandidature(p.getIdCandidature())
                .map(CandidatureInfo::email)
                .filter(email -> !blanc(email))
                .ifPresent(email -> emails.envoyer(email, sujet, contenu));
    }

    String intitulePoste(PropositionEmbauche p) {
        return p.getPoste() != null ? p.getPoste().getIntitule() : "";
    }

    private boolean blanc(String s) {
        return s == null || s.isBlank();
    }

    String lien(PropositionEmbauche p) {
        return "/propositions/" + p.getId();
    }
}