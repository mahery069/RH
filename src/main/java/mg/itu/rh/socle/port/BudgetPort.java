package mg.itu.rh.socle.port;

import java.math.BigDecimal;

public interface BudgetPort {

    /**
     * Récupère le budget disponible pour un centre de coût et une année
     */
    BigDecimal getBudgetDisponible(Long idCentreCout, Integer annee);

    /**
     * Récupère le budget alloué pour un centre de coût et une année
     */
    BigDecimal getBudgetAlloue(Long idCentreCout, Integer annee);

    /**
     * Récupère le montant engagé (BC non encore facturés) pour un centre de coût
     */
    BigDecimal getMontantEngage(Long idCentreCout, Integer annee);

    /**
     * Récupère le montant consommé (factures payées) pour un centre de coût
     */
    BigDecimal getMontantConsomme(Long idCentreCout, Integer annee);

    /**
     * Vérifie si une dépense est possible compte tenu du budget disponible
     */
    boolean verifierDisponibilite(Long idCentreCout, Integer annee, BigDecimal montant);

    /**
     * Réserve un montant du budget (engagement)
     */
    void reserverBudget(Long idCentreCout, Integer annee, BigDecimal montant);

    /**
     * Consomme un montant du budget (facturation)
     */
    void consommerBudget(Long idCentreCout, Integer annee, BigDecimal montant);

    /**
     * Libère un montant réservé (annulation de BC)
     */
    void libererReservation(Long idCentreCout, Integer annee, BigDecimal montant);
}
