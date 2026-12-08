package mg.itu.rh.commun.paie;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * DTO pour les variables de paie générées par les modules (congés, temps, etc.)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VariablePaieDto {

    private Long idEmploye;
    private String matricule;
    private Integer annee;
    private Integer mois;

    // Source de la variable (HEURES_SUP, MINUTES_RETARD, JOURS_CONGES_PAYES, etc.)
    private String source;

    // Code de la variable (ex: HS_25, HS_50, RETARD, CP_PRIS, etc.)
    private String code;

    // Libellé de la variable
    private String libelle;

    // Valeur (heures, jours, montant, etc.)
    private BigDecimal valeur;

    // Unité (HEURES, JOURS, EUROS, etc.)
    private String unite;
}
