package mg.itu.rh.reception.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * DTO pour les lignes de Bon de Commande (venant du module M2 Achat).
 * Contient les quantités commandées, déjà reçues, et restantes à recevoir.
 */
public record BonCommandeLigneDto(
        Long idBcLigne,
        Long idArticle,
        String articleCode,
        String articleLibelle,
        String unite,
        BigDecimal qteCommandee,
        BigDecimal qteDejaRecue,
        BigDecimal qteRestante,
        String lot,
        LocalDate datePeremption
) {}