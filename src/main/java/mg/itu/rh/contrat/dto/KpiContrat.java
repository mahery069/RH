package mg.itu.rh.contrat.dto;

import java.util.Map;

public record KpiContrat(
    long nombreContratsActifsTotal,
    Map<String, Long> nombreContratsActifsParType,
    long nombreContratsExpirantDans30Jours,
    double dureeMoyenneContratsJours,
    double tauxRenouvellement,
    long nombreOnboardingsEnCours,
    double tauxAvancementMoyenOnboardings,
    long nombreTachesEnRetard
) {}
