package mg.itu.rh.finance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Data
public class FactureForm {

    private Long id;

    @NotBlank
    private String numeroFactureFournisseur;

    @NotNull
    private Long idFournisseur;

    private Long idBonCommande;
    private Long idBonReception;

    @NotNull
    private LocalDate dateFacture;

    private LocalDate dateEcheance;

    private BigDecimal tauxTva = new BigDecimal("20");

    private List<LigneForm> lignes = new ArrayList<>();

    @Data
    public static class LigneForm {
        private Long idLigneBonCommande;
        private Long idLigneBonReception;
        @NotBlank
        private String designation;
        @NotNull
        private Integer quantite;
        @NotNull
        private BigDecimal prixUnitaireHt;
        private BigDecimal tauxTva;
    }
}
