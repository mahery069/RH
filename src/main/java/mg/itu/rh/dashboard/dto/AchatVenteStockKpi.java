package mg.itu.rh.dashboard.dto;

import java.math.BigDecimal;
import java.util.Map;

public record AchatVenteStockKpi(
    // M1 - Demandes d'achat
    Map<String, Long> demandesParStatut,
    Double delaiMoyenValidationJours,
    Double pourcentageServiesParStock,
    
    // M2 - Consultation/BC
    BigDecimal economieRealisee,
    Double nombreMoyenOffresParConsultation,
    
    // M3 - Réception
    Double tauxLivraisonConforme,
    long ralEnCours,
    long retardsLivraison,
    long reclamations,
    
    // M4 - Facturation
    long facturesBloquees,
    BigDecimal montantAPayerCetteSemaine,
    long retardsPaiement,
    BigDecimal encaissementsAttendus,
    BigDecimal tresoreriePrevisionnelle,
    
    // M5 - Stock/Ventes
    BigDecimal valeurStockDisponible,
    long rupturesStock,
    BigDecimal valeurStockQuarantaine,
    long ecartsInventaire,
    BigDecimal caVentes,
    
    // Transversal - Budget
    Map<String, BudgetParCentre> budgetParCentre
) {
    
    public record BudgetParCentre(
        String centre,
        BigDecimal alloue,
        BigDecimal engage,
        BigDecimal consomme
    ) {}

    public long totalDemandes() {
        return demandesParStatut.values().stream().mapToLong(Long::longValue).sum();
    }
}
