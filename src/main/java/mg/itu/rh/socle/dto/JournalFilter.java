package mg.itu.rh.socle.dto;

import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public class JournalFilter {
    private String entite;
    private Long idEntite;
    private String action;
    private Long utilisateurId;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateDebut;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateFin;

    // Getters and Setters
    public String getEntite() { return entite; }
    public void setEntite(String entite) { this.entite = entite; }

    public Long getIdEntite() { return idEntite; }
    public void setIdEntite(Long idEntite) { this.idEntite = idEntite; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public Long getUtilisateurId() { return utilisateurId; }
    public void setUtilisateurId(Long utilisateurId) { this.utilisateurId = utilisateurId; }

    public LocalDate getDateDebut() { return dateDebut; }
    public void setDateDebut(LocalDate dateDebut) { this.dateDebut = dateDebut; }

    public LocalDate getDateFin() { return dateFin; }
    public void setDateFin(LocalDate dateFin) { this.dateFin = dateFin; }
}