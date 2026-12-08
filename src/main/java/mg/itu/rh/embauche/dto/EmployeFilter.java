package mg.itu.rh.embauche.dto;

import mg.itu.rh.embauche.model.StatutEmployeEnum;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public class EmployeFilter {
    private String nom;
    private String matricule;
    private StatutEmployeEnum statut;
    private Long departementId;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate embaucheDu;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate embaucheAu;

    // Getters and Setters
    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public String getMatricule() { return matricule; }
    public void setMatricule(String matricule) { this.matricule = matricule; }

    public StatutEmployeEnum getStatut() { return statut; }
    public void setStatut(StatutEmployeEnum statut) { this.statut = statut; }

    public Long getDepartementId() { return departementId; }
    public void setDepartementId(Long departementId) { this.departementId = departementId; }

    public LocalDate getEmbaucheDu() { return embaucheDu; }
    public void setEmbaucheDu(LocalDate embaucheDu) { this.embaucheDu = embaucheDu; }

    public LocalDate getEmbaucheAu() { return embaucheAu; }
    public void setEmbaucheAu(LocalDate embaucheAu) { this.embaucheAu = embaucheAu; }
}