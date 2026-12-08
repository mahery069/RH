package mg.itu.rh.besoin.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import mg.itu.rh.besoin.model.TypeDemande;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;

public class DemandeForm {

    private TypeDemande type;

    // --- CREATION : le nouveau poste est cree au statut PROPOSE avec la demande
    private String nouveauPosteIntitule;
    private String nouveauPosteDescription;
    private BigDecimal salaireMin;
    private BigDecimal salaireMax;

    // --- REMPLACEMENT : poste existant et affectation remplacee
    private Long posteId;
    private Long idAffectationRemplacee;

    // --- Communs
    @NotNull(message = "Le departement est obligatoire")
    private Long departementId;

    @NotNull(message = "L'effectif est obligatoire")
    @Min(value = 1, message = "L'effectif doit etre au moins 1")
    private Integer effectifDemande = 1;

    @NotNull(message = "Le motif est obligatoire")
    private Long motifId;

    private String commentaireMotif;

    @NotNull(message = "Le budget est obligatoire")
    @DecimalMin(value = "0.01", message = "Le budget doit etre strictement positif")
    private BigDecimal budgetPropose;

    @NotNull(message = "La date souhaitee est obligatoire")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateSouhaitee;

    // Getters and Setters
    public TypeDemande getType() { return type; }
    public void setType(TypeDemande type) { this.type = type; }

    public String getNouveauPosteIntitule() { return nouveauPosteIntitule; }
    public void setNouveauPosteIntitule(String nouveauPosteIntitule) { this.nouveauPosteIntitule = nouveauPosteIntitule; }

    public String getNouveauPosteDescription() { return nouveauPosteDescription; }
    public void setNouveauPosteDescription(String nouveauPosteDescription) { this.nouveauPosteDescription = nouveauPosteDescription; }

    public BigDecimal getSalaireMin() { return salaireMin; }
    public void setSalaireMin(BigDecimal salaireMin) { this.salaireMin = salaireMin; }

    public BigDecimal getSalaireMax() { return salaireMax; }
    public void setSalaireMax(BigDecimal salaireMax) { this.salaireMax = salaireMax; }

    public Long getPosteId() { return posteId; }
    public void setPosteId(Long posteId) { this.posteId = posteId; }

    public Long getIdAffectationRemplacee() { return idAffectationRemplacee; }
    public void setIdAffectationRemplacee(Long idAffectationRemplacee) { this.idAffectationRemplacee = idAffectationRemplacee; }

    public Long getDepartementId() { return departementId; }
    public void setDepartementId(Long departementId) { this.departementId = departementId; }

    public Integer getEffectifDemande() { return effectifDemande; }
    public void setEffectifDemande(Integer effectifDemande) { this.effectifDemande = effectifDemande; }

    public Long getMotifId() { return motifId; }
    public void setMotifId(Long motifId) { this.motifId = motifId; }

    public String getCommentaireMotif() { return commentaireMotif; }
    public void setCommentaireMotif(String commentaireMotif) { this.commentaireMotif = commentaireMotif; }

    public BigDecimal getBudgetPropose() { return budgetPropose; }
    public void setBudgetPropose(BigDecimal budgetPropose) { this.budgetPropose = budgetPropose; }

    public LocalDate getDateSouhaitee() { return dateSouhaitee; }
    public void setDateSouhaitee(LocalDate dateSouhaitee) { this.dateSouhaitee = dateSouhaitee; }
}
