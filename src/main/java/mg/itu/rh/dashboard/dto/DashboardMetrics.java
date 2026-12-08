package mg.itu.rh.dashboard.dto;

import mg.itu.rh.recrutement.model.StatutCandidature;

import java.util.Map;

public record DashboardMetrics(
        Map<String, Long> demandesEnAttenteParEtape,
        long offresOuvertes,
        Map<StatutCandidature, Long> candidaturesParStatut,
        Double tauxCandidatureVersEmbauche,
        long contratsExpirantBientot,
        long onboardingsEnCours,
        Double delaiMoyenValidationJours
) {
}
