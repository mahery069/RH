package mg.itu.rh.finance.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class AvoirForm {
    
    private Long id;
    
    private String numero;
    
    @NotNull
    private Long idFournisseur;
    
    private Long idBonRetour;
    
    private Long idReclamation;
    
    @NotNull
    @DecimalMin("0.01")
    private BigDecimal montantHt;
    
    @NotNull
    @DecimalMin("0")
    private BigDecimal tauxTva = new BigDecimal("20.00");
    
    @NotBlank
    private String motif;
    
    private Long idFactureImputee;
}
