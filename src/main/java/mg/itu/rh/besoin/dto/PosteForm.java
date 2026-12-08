package mg.itu.rh.besoin.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public class PosteForm {

    @NotBlank(message = "L'intitule est obligatoire")
    @Size(max = 150, message = "150 caracteres maximum")
    private String intitule;

    @NotNull(message = "Le departement est obligatoire")
    private Long departementId;

    private String description;

    @DecimalMin(value = "0.00", message = "Le salaire minimum doit etre positif")
    private BigDecimal salaireMin;

    @DecimalMin(value = "0.00", message = "Le salaire maximum doit etre positif")
    private BigDecimal salaireMax;

    @NotNull(message = "L'effectif autorise est obligatoire")
    @Min(value = 1, message = "L'effectif autorise doit etre au moins 1")
    private Integer effectifAutorise = 1;

    // Getters and Setters
    public String getIntitule() { return intitule; }
    public void setIntitule(String intitule) { this.intitule = intitule; }

    public Long getDepartementId() { return departementId; }
    public void setDepartementId(Long departementId) { this.departementId = departementId; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public BigDecimal getSalaireMin() { return salaireMin; }
    public void setSalaireMin(BigDecimal salaireMin) { this.salaireMin = salaireMin; }

    public BigDecimal getSalaireMax() { return salaireMax; }
    public void setSalaireMax(BigDecimal salaireMax) { this.salaireMax = salaireMax; }

    public Integer getEffectifAutorise() { return effectifAutorise; }
    public void setEffectifAutorise(Integer effectifAutorise) { this.effectifAutorise = effectifAutorise; }
}
