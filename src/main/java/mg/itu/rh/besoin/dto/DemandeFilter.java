package mg.itu.rh.besoin.dto;

import mg.itu.rh.besoin.model.StatutDemande;
import mg.itu.rh.besoin.model.TypeDemande;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public class DemandeFilter {
    private String reference;
    private StatutDemande statut;
    private TypeDemande type;
    private Long departementId;
    private Long demandeurId;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateDebut;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateFin;

    // Getters and Setters
    public String getReference() { return reference; }
    public void setReference(String reference) { this.reference = reference; }

    public StatutDemande getStatut() { return statut; }
    public void setStatut(StatutDemande statut) { this.statut = statut; }

    public TypeDemande getType() { return type; }
    public void setType(TypeDemande type) { this.type = type; }

    public Long getDepartementId() { return departementId; }
    public void setDepartementId(Long departementId) { this.departementId = departementId; }

    public Long getDemandeurId() { return demandeurId; }
    public void setDemandeurId(Long demandeurId) { this.demandeurId = demandeurId; }

    public LocalDate getDateDebut() { return dateDebut; }
    public void setDateDebut(LocalDate dateDebut) { this.dateDebut = dateDebut; }

    public LocalDate getDateFin() { return dateFin; }
    public void setDateFin(LocalDate dateFin) { this.dateFin = dateFin; }
}
