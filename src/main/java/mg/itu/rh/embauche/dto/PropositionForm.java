package mg.itu.rh.embauche.dto;

import jakarta.validation.constraints.*;
import mg.itu.rh.embauche.model.TypeContrat;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;

public class PropositionForm {

    @NotNull(message = "La candidature est obligatoire")
    private Long idCandidature;

    @NotNull(message = "Le salaire est obligatoire")
    @Positive(message = "Le salaire doit etre positif")
    private BigDecimal salairePropose;

    @NotBlank(message = "Les horaires sont obligatoires")
    @Size(max = 150)
    private String horaires;

    @NotBlank(message = "Le lieu de travail est obligatoire")
    @Size(max = 150)
    private String lieuTravail;

    @NotNull(message = "La date de debut est obligatoire")
    @Future(message = "La date de debut doit etre dans le futur")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateDebutPrevue;

    @NotNull(message = "Le type de contrat est obligatoire")
    private TypeContrat typeContrat = TypeContrat.CE;

    @NotNull(message = "La date limite de reponse est obligatoire")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateLimiteReponse;

    // Getters and Setters
    public Long getIdCandidature() { return idCandidature; }
    public void setIdCandidature(Long idCandidature) { this.idCandidature = idCandidature; }

    public BigDecimal getSalairePropose() { return salairePropose; }
    public void setSalairePropose(BigDecimal salairePropose) { this.salairePropose = salairePropose; }

    public String getHoraires() { return horaires; }
    public void setHoraires(String horaires) { this.horaires = horaires; }

    public String getLieuTravail() { return lieuTravail; }
    public void setLieuTravail(String lieuTravail) { this.lieuTravail = lieuTravail; }

    public LocalDate getDateDebutPrevue() { return dateDebutPrevue; }
    public void setDateDebutPrevue(LocalDate dateDebutPrevue) { this.dateDebutPrevue = dateDebutPrevue; }

    public TypeContrat getTypeContrat() { return typeContrat; }
    public void setTypeContrat(TypeContrat typeContrat) { this.typeContrat = typeContrat; }

    public LocalDate getDateLimiteReponse() { return dateLimiteReponse; }
    public void setDateLimiteReponse(LocalDate dateLimiteReponse) { this.dateLimiteReponse = dateLimiteReponse; }
}