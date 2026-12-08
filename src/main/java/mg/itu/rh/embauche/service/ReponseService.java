package mg.itu.rh.embauche.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.embauche.model.Employe;
import mg.itu.rh.embauche.model.PropositionEmbauche;
import mg.itu.rh.embauche.model.ReponseCondition;
import mg.itu.rh.embauche.model.StatutPropositionEnum;
import mg.itu.rh.embauche.port.RecrutementPort;
import mg.itu.rh.embauche.repository.PropositionEmbaucheRepository;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.NotificationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 2.3 - Reponse du candidat : conditions, acceptation (suivie de la
 * conversion), refus.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class ReponseService {

    private final PropositionEmbaucheService propositions;
    private final PropositionEmbaucheRepository repo;
    private final EmbaucheService embauche;
    private final RecrutementPort recrutement;
    private final JournalService journal;
    private final NotificationService notifications;
    private final AccessGuard guard;

    /**
     * reponses : id de ReponseCondition -> true (oui) / false (non). Les absents
     * restent sans reponse.
     */
    public PropositionEmbauche enregistrerReponses(Long idProposition, Map<Long, Boolean> reponses) {
        guard.requireRole("RH");
        PropositionEmbauche p = propositions.getById(idProposition);
        propositions.exigerStatut(p, StatutPropositionEnum.ENVOYEE, "completee");
        LocalDateTime maintenant = LocalDateTime.now();
        int nb = 0;
        for (ReponseCondition r : p.getReponses()) {
            Boolean valeur = reponses.get(r.getId());
            if (valeur != null && !valeur.equals(r.getReponse())) {
                r.setReponse(valeur);
                r.setDateReponse(maintenant);
                nb++;
            }
        }
        if (nb > 0) {
            journal.enregistrer("PROPOSITION", p.getId(), "REPONDRE_CONDITIONS", null, null,
                    nb + " reponse(s) enregistree(s)");
        }
        return repo.save(p);
    }

    /**
     * Le candidat accepte : la proposition passe a ACCEPTEE puis
     * EmbaucheService.convertirEnEmploye()
     * s'execute dans la meme transaction (M3-RG08). Si la conversion echoue,
     * l'acceptation est annulee aussi.
     * motifDerogation : obligatoire seulement si une condition obligatoire a recu
     * NON (M3-RG06).
     */
    public Employe accepter(Long idProposition, String motifDerogation) {
        guard.requireRole("RH");
        PropositionEmbauche p = propositions.getById(idProposition);
        propositions.exigerStatut(p, StatutPropositionEnum.ENVOYEE, "acceptee");
        if (p.getDateLimiteReponse().isBefore(LocalDate.now())) {
            throw new RegleMetierException("La date limite (" + p.getDateLimiteReponse() + ") est depassee : "
                    + "la proposition passe a EXPIREE (M3-RG04)");
        }
        long sansReponse = p.getReponses().stream().filter(r -> r.getReponse() == null).count();
        if (sansReponse > 0) {
            throw new RegleMetierException(sansReponse + " condition(s) sans reponse : le candidat doit repondre "
                    + "oui ou non a chaque condition (M3-RG05)");
        }
        List<String> bloquantes = p.getReponses().stream()
                .filter(r -> r.isBloquante() && r.getReponse() != null && !r.getReponse())
                .map(ReponseCondition::getLibelle).toList();
        if (!bloquantes.isEmpty()) {
            // La derogation est requise seulement apres avoir atteint la limite de relances (3)
            if (p.getNbRelances() < 3) {
                throw new RegleMetierException("Le candidat a repondu NON a une condition obligatoire ("
                        + String.join(", ", bloquantes) + ") : relancez le candidat (relance n°" + (p.getNbRelances() + 1) + ")");
            }
            if (motifDerogation == null || motifDerogation.isBlank()) {
                throw new RegleMetierException("Le candidat a repondu NON a une condition obligatoire ("
                        + String.join(", ", bloquantes) + ") : une decision motivee de la RH est requise (M3-RG06)");
            }
            p.setMotifDerogation(motifDerogation.trim());
            journal.enregistrer("PROPOSITION", p.getId(), "DEROGATION_CONDITIONS", null, null,
                    String.join(", ", bloquantes) + " : " + motifDerogation.trim());
        }
        propositions.controlerEffectifRestant(p.getDemande());

        p.setDateReponse(LocalDateTime.now());
        propositions.changerStatut(p, StatutPropositionEnum.ACCEPTEE, "ACCEPTER", null);

        Employe e = embauche.convertirEnEmploye(p.getId());

        notifications.notifier(p.getDemande().getIdDemandeur(), e.getNomComplet() + " rejoindra le poste "
                + p.getPoste().getIntitule() + " le " + p.getDateDebutPrevue(), "/employes/" + e.getId());
        propositions.envoyerEmailCandidat(p, "Bienvenue - confirmation de votre embauche",
                "Bonjour " + p.getNomCandidat() + ",\n\n"
                        + "Nous avons bien recu votre acceptation de la proposition " + p.getReference()
                        + " pour le poste de " + propositions.intitulePoste(p) + ".\n"
                        + "Votre matricule : " + e.getMatricule() + "\n"
                        + "Date de prise de poste : " + p.getDateDebutPrevue() + "\n"
                        + "Lieu : " + p.getLieuTravail() + "\n\n"
                        + "Bienvenue parmi nous !\nLe service des Ressources Humaines");
        return e;

    }

    public PropositionEmbauche refuser(Long idProposition, String motif) {
        guard.requireRole("RH");
        if (motif == null || motif.isBlank()) {
            throw new RegleMetierException("Le motif du refus est obligatoire");
        }
        PropositionEmbauche p = propositions.getById(idProposition);
        propositions.exigerStatut(p, StatutPropositionEnum.ENVOYEE, "refusee");
        p.setMotifRefus(motif.trim());
        p.setDateReponse(LocalDateTime.now());
        propositions.changerStatut(p, StatutPropositionEnum.REFUSEE, "REFUSER", motif.trim());
        recrutement.marquerRefusee(p.getIdCandidature(), motif.trim());
        notifications.notifierRole("RH", "Proposition " + p.getReference() + " refusee par " + p.getNomCandidat()
                + " : proposer au candidat suivant ?", propositions.lien(p));
        propositions.envoyerEmailCandidat(p, "Proposition d'embauche " + p.getReference() + " - refus enregistre",
                "Bonjour " + p.getNomCandidat() + ",\n\n"
                        + "Nous avons bien pris note de votre refus de la proposition " + p.getReference()
                        + " (" + propositions.intitulePoste(p) + ").\n"
                        + "Nous vous remercions de l'interet porte a notre entreprise.\n\n"
                        + "Cordialement,\nLe service des Ressources Humaines");
        return p;

    }

    /**
     * Relancer le candidat sur les conditions d'embauche.
     * Incremente le compteur de relances et remet les reponses a null pour permettre une nouvelle saisie.
     */
    public PropositionEmbauche relancer(Long idProposition) {
        guard.requireRole("RH");
        PropositionEmbauche p = propositions.getById(idProposition);
        propositions.exigerStatut(p, StatutPropositionEnum.ENVOYEE, "relancee");
        
        // Verifier qu'il y a au moins une condition bloquante (reponse NON)
        boolean aConditionsBloquantes = p.getReponses().stream()
                .anyMatch(r -> r.isBloquante() && r.getReponse() != null && !r.getReponse());
        if (!aConditionsBloquantes) {
            throw new RegleMetierException("Aucune condition bloquante (NON) : la relance n'est pas necessaire");
        }
        
        // Limiter le nombre de relances (ex: max 3)
        if (p.getNbRelances() >= 3) {
            throw new RegleMetierException("Nombre maximum de relances atteint (3) : utilisez la derogation RH");
        }
        
        // Incrementer le compteur de relances
        p.setNbRelances(p.getNbRelances() + 1);
        
        // Remettre les reponses a null pour permettre une nouvelle saisie
        LocalDateTime maintenant = LocalDateTime.now();
        for (ReponseCondition r : p.getReponses()) {
            r.setReponse(null);
            r.setDateReponse(null);
        }
        
        journal.enregistrer("PROPOSITION", p.getId(), "RELANCE_CONDITIONS", null, null,
                "Relance n°" + p.getNbRelances() + " envoyee au candidat");
        
        return repo.save(p);
    }
}
