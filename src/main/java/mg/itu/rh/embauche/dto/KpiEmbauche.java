package mg.itu.rh.embauche.dto;

import java.util.Map;

/**
 * Indicateurs de la section 5 du module 3. tauxAcceptation en %,
 * delaiMoyenReponse en jours (null si aucune donnee).
 */
public record KpiEmbauche(
        long propositionsEnvoyees,
        Double tauxAcceptation,
        Double delaiMoyenReponseJours,
        long propositionsExpirees,
        Map<String, Long> embauchesParMois,
        long employesActifs) {
}