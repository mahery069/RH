package mg.itu.rh.recrutement.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.recrutement.model.Candidature;
import mg.itu.rh.recrutement.model.OffreRecrutement;
import mg.itu.rh.recrutement.model.StatutCandidature;
import mg.itu.rh.recrutement.model.StatutOffre;
import mg.itu.rh.recrutement.repository.CandidatureRepository;
import mg.itu.rh.recrutement.repository.EvaluationRepository;
import mg.itu.rh.recrutement.repository.OffreRecrutementRepository;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.NotificationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional
public class DecisionCandidatureService {

    private final CandidatureRepository candidatureRepo;
    private final OffreRecrutementRepository offreRepo;
    private final EvaluationRepository evaluationRepo;
    private final JournalService journal;
    private final NotificationService notifications;
    private final AccessGuard accessGuard;

    public Candidature decider(Long idCandidature, String decision, String motif) {
        accessGuard.requireRole("RH", "ADMIN");
        Candidature candidature = candidatureRepo.findById(idCandidature)
                .orElseThrow(() -> new RegleMetierException("Candidature introuvable : " + idCandidature));

        String decisionNorm = decision == null ? "" : decision.trim();
        if (decisionNorm.isBlank()) {
            throw new RegleMetierException("La décision est obligatoire");
        }

        if ("PRESELECTIONNER".equalsIgnoreCase(decisionNorm) || "PRESELECTIONNEE".equalsIgnoreCase(decisionNorm)
                || "PRESELECTION".equalsIgnoreCase(decisionNorm)) {
            return preselectionner(candidature);
        }
        if ("ECARTER".equalsIgnoreCase(decisionNorm) || "ECARTEE".equalsIgnoreCase(decisionNorm)) {
            return ecarter(candidature, motif);
        }
        if ("RETENU".equalsIgnoreCase(decisionNorm)) {
            return retenir(candidature, motif);
        }
        if ("REFUSE".equalsIgnoreCase(decisionNorm)) {
            return refuser(candidature, motif);
        }
        if ("LISTE_ATTENTE".equalsIgnoreCase(decisionNorm)) {
            return mettreEnListeAttente(candidature, motif);
        }

        throw new RegleMetierException("Décision inconnue : " + decision);
    }

    public Candidature preselectionner(Candidature candidature) {
        validerTransition(candidature, StatutCandidature.PRESELECTIONNEE, Set.of(StatutCandidature.EN_ATTENTE));
        StatutCandidature ancien = candidature.getStatut();
        candidature.setStatut(StatutCandidature.PRESELECTIONNEE);
        candidature = candidatureRepo.save(candidature);
        journal.enregistrer("CANDIDATURE", candidature.getId(), "PRESELECTIONNER", ancien.name(),
                StatutCandidature.PRESELECTIONNEE.name(), null);
        return candidature;
    }

    @Deprecated
    public Candidature presselectionner(Candidature candidature) {
        return preselectionner(candidature);
    }

    public Candidature ecarter(Candidature candidature, String motif) {
        if (motif == null || motif.isBlank()) {
            throw new RegleMetierException("Le motif de l'écart est obligatoire");
        }
        validerTransition(candidature, StatutCandidature.ECARTEE, Set.of(StatutCandidature.EN_ATTENTE, StatutCandidature.PRESELECTIONNEE, StatutCandidature.LISTE_ATTENTE));
        StatutCandidature ancien = candidature.getStatut();
        candidature.setMotif(motif);
        candidature.setStatut(StatutCandidature.ECARTEE);
        candidature = candidatureRepo.save(candidature);
        notifications.notifierRole("RH", "Candidature écartée : " + candidature.getCandidat().getNom() + " " + candidature.getCandidat().getPrenom(), "/candidatures/" + candidature.getId());
        journal.enregistrer("CANDIDATURE", candidature.getId(), "ECARTER", ancien.name(), StatutCandidature.ECARTEE.name(), motif);
        return candidature;
    }

    private Candidature retenir(Candidature candidature, String motif) {
        validerTransition(candidature, StatutCandidature.RETENUE, Set.of(StatutCandidature.EN_ATTENTE, StatutCandidature.PRESELECTIONNEE, StatutCandidature.LISTE_ATTENTE));
        if (!aAuMoinsUneEvaluation(candidature)) {
            throw new RegleMetierException("La candidature doit avoir au moins une évaluation avant d'être retenue");
        }
        StatutCandidature ancien = candidature.getStatut();

        OffreRecrutement offre = candidature.getOffre();
        OffreRecrutement offreVerrouillee = offreRepo.findByIdForUpdate(offre.getId())
                .orElseThrow(() -> new RegleMetierException("Offre introuvable : " + offre.getId()));

        long retenusExistants = candidatureRepo.countByOffreIdAndStatutIn(offreVerrouillee.getId(), Set.of(
                StatutCandidature.RETENUE,
                StatutCandidature.PROPOSITION_ENVOYEE,
                StatutCandidature.ACCEPTEE));

        if (offreVerrouillee.getDemande() != null && retenusExistants >= offreVerrouillee.getDemande().getEffectifDemande()) {
            throw new RegleMetierException("Effectif atteint : la demande ne peut plus retenir de candidat");
        }

        candidature.setMotif(motif);
        candidature.setStatut(StatutCandidature.RETENUE);
        candidature = candidatureRepo.save(candidature);

        if (offreVerrouillee.getDemande() != null) {
            long totalRetenus = candidatureRepo.countByOffreIdAndStatutIn(offreVerrouillee.getId(), Set.of(
                    StatutCandidature.RETENUE,
                    StatutCandidature.PROPOSITION_ENVOYEE,
                    StatutCandidature.ACCEPTEE));
            if (totalRetenus >= offreVerrouillee.getDemande().getEffectifDemande()) {
                StatutOffre ancienStatut = offreVerrouillee.getStatut();
                offreVerrouillee.setStatut(StatutOffre.CLOTUREE);
                offreVerrouillee.setDateCloture(LocalDate.now());
                offreRepo.save(offreVerrouillee);
                journal.enregistrer("OFFRE", offreVerrouillee.getId(), "CLOTURER_EFFECTIF", ancienStatut.name(), StatutOffre.CLOTUREE.name(), "Effectif atteint");
            }
        }

        notifications.notifierRole("RH", "Candidature retenue : " + candidature.getCandidat().getNom() + " " + candidature.getCandidat().getPrenom(), "/candidatures/" + candidature.getId());
        journal.enregistrer("CANDIDATURE", candidature.getId(), "RETENU", ancien.name(), StatutCandidature.RETENUE.name(), motif);
        return candidature;
    }

    private Candidature refuser(Candidature candidature, String motif) {
        validerTransition(candidature, StatutCandidature.REFUSEE, Set.of(StatutCandidature.EN_ATTENTE, StatutCandidature.PRESELECTIONNEE, StatutCandidature.LISTE_ATTENTE, StatutCandidature.RETENUE));
        if (motif == null || motif.isBlank()) {
            throw new RegleMetierException("Le motif du refus est obligatoire");
        }
        StatutCandidature ancien = candidature.getStatut();
        candidature.setMotif(motif);
        candidature.setStatut(StatutCandidature.REFUSEE);
        candidature = candidatureRepo.save(candidature);
        notifications.notifierRole("RH", "Candidature refusée : " + candidature.getCandidat().getNom() + " " + candidature.getCandidat().getPrenom(), "/candidatures/" + candidature.getId());
        journal.enregistrer("CANDIDATURE", candidature.getId(), "REFUSER", ancien.name(), StatutCandidature.REFUSEE.name(), motif);
        return candidature;
    }

    private Candidature mettreEnListeAttente(Candidature candidature, String motif) {
        validerTransition(candidature, StatutCandidature.LISTE_ATTENTE, Set.of(StatutCandidature.EN_ATTENTE, StatutCandidature.PRESELECTIONNEE));
        StatutCandidature ancien = candidature.getStatut();
        candidature.setMotif(motif);
        candidature.setStatut(StatutCandidature.LISTE_ATTENTE);
        Candidature sauvegardee = candidatureRepo.save(candidature);
        if (sauvegardee == null) {
            sauvegardee = candidature;
        }
        journal.enregistrer("CANDIDATURE", candidature.getId(), "LISTE_ATTENTE", ancien.name(), StatutCandidature.LISTE_ATTENTE.name(), motif);
        return sauvegardee;
    }

    private boolean aAuMoinsUneEvaluation(Candidature candidature) {
        if (candidature.getId() == null) {
            return false;
        }
        return evaluationRepo.existsByEntretienCandidatureId(candidature.getId());
    }

    private void validerTransition(Candidature candidature, StatutCandidature nouveau, Set<StatutCandidature> autorises) {
        if (candidature == null) {
            throw new RegleMetierException("Candidature introuvable");
        }
        if (candidature.getStatut() == null || !autorises.contains(candidature.getStatut())) {
            throw new RegleMetierException("Transition impossible depuis le statut " + (candidature.getStatut() == null ? "inconnu" : candidature.getStatut()) + " vers " + nouveau);
        }
        if (estFinale(candidature.getStatut())) {
            throw new RegleMetierException("Cette candidature est déjà clôturée ou la décision finale est invalide");
        }
    }

    private boolean estFinale(StatutCandidature statut) {
        if (statut == null) {
            return false;
        }
        return statut == StatutCandidature.ACCEPTEE
                || statut == StatutCandidature.REFUSEE
                || statut == StatutCandidature.ECARTEE
                || statut == StatutCandidature.CLOTUREE;
    }
}
