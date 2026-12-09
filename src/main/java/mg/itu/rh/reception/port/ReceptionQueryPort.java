package mg.itu.rh.reception.port;

import java.math.BigDecimal;

/**
 * Interface fournie par le Module 3 pour le Module 4 (Facturation).
 * Permet le rapprochement 3 pièces : BC × Réception × Facture.
 */
public interface ReceptionQueryPort {

    /**
     * Quantité acceptée cumulée pour une ligne de BC (somme des BR VALIDE).
     * @return BigDecimal (0 si aucune réception validée)
     */
    BigDecimal quantiteAcceptee(Long idBcLigne);

    /**
     * Quantité retournée cumulée pour une ligne de BC (somme des retours VALIDE).
     * @return BigDecimal (0 si aucun retour validé)
     */
    BigDecimal quantiteRetournee(Long idBcLigne);

    /**
     * Reliquat (RAL) = Quantité commandée - Quantité acceptée cumulée.
     * Calculé à la volée, jamais stocké.
     * @return BigDecimal (peut être négatif si surplus > reliquat)
     */
    BigDecimal reliquat(Long idBcLigne);

    /**
     * Surplus cumulé pour une ligne de BC (somme des qte_surplus des BR VALIDE).
     * @return BigDecimal (0 si aucun surplus)
     */
    BigDecimal surplus(Long idBcLigne);

    /**
     * Vérifie si une ligne de BC a déjà été reçue (au moins une BR VALIDE avec qte_acceptee > 0).
     */
    boolean aEteRecue(Long idBcLigne);
}