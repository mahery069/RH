package mg.itu.rh.embauche.dto;

import mg.itu.rh.embauche.model.StatutPropositionEnum;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public class PropositionFilter {
    private StatutPropositionEnum statut;
    private Long idOffre;
    private String candidat;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateDebut;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateFin;

    // Getters and Setters
    public StatutPropositionEnum getStatut() { return statut; }
    public void setStatut(StatutPropositionEnum statut) { this.statut = statut; }

    public Long getIdOffre() { return idOffre; }
    public void setIdOffre(Long idOffre) { this.idOffre = idOffre; }

    public String getCandidat() { return candidat; }
    public void setCandidat(String candidat) { this.candidat = candidat; }

    public LocalDate getDateDebut() { return dateDebut; }
    public void setDateDebut(LocalDate dateDebut) { this.dateDebut = dateDebut; }

    public LocalDate getDateFin() { return dateFin; }
    public void setDateFin(LocalDate dateFin) { this.dateFin = dateFin; }
}