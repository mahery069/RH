package mg.itu.rh.finance.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class PaiementForm {

    @NotNull
    private Long idFacture;

    @NotNull
    @Positive
    private BigDecimal montant;

    @NotNull
    private LocalDate datePaiement;

    @NotNull
    private String modePaiement; // VIREMENT, CHEQUE, ESPECES, MOBILE_MONEY

    private String referenceBancaire;
    private String commentaire;
}
