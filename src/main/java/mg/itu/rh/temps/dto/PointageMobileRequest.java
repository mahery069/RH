package mg.itu.rh.temps.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import mg.itu.rh.temps.model.AppareilEmploye;
import mg.itu.rh.temps.model.Pointage;

import java.math.BigDecimal;

public record PointageMobileRequest(
        @NotNull Pointage.Mode mode,
        String jeton,
        @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") BigDecimal latitude,
        @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") BigDecimal longitude,
        @NotNull @DecimalMin("0.0") BigDecimal precision,
        @NotBlank String identifiantAppareil,
        String nomAppareil,
        @NotNull AppareilEmploye.Plateforme plateforme) {
}
