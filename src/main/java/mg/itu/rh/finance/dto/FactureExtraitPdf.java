package mg.itu.rh.finance.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Données extraites d'une facture PDF par OCR.
 * Utilisé pour le pré-remplissage du formulaire de saisie.
 */
@Data
@Builder
public class FactureExtraitPdf {
    private String numeroFactureFournisseur;
    private LocalDate dateFacture;
    private LocalDate dateEcheance;
    private Long idFournisseur;
    private BigDecimal montantHt;
    private BigDecimal montantTva;
    private BigDecimal montantTtc;
    private String fournisseurNom;
    private boolean extractionReussie;
    private String messageErreur;
}
