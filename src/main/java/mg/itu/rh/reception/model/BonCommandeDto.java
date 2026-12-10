package mg.itu.rh.reception.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * DTO pour les données de Bon de Commande (venant du module M2 Achat).
 * Utilisé par Reception pour l'affichage et la réception mobile.
 */
public record BonCommandeDto(
        Long id,
        String numero,
        String fournisseur,
        LocalDate dateLivraisonPrevue,
        String statut,
        BigDecimal montantTotal,
        List<BonCommandeLigneDto> lignes
) {}