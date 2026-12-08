package mg.itu.rh.contrat.model;

import jakarta.persistence.*;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "modele_onboarding")
@NoArgsConstructor
public class ModeleOnboarding extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nom;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    private Boolean actif;

    @OneToMany(mappedBy = "modeleOnboarding", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ModeleTache> taches = new ArrayList<>();

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Boolean getActif() { return actif; }
    public void setActif(Boolean actif) { this.actif = actif; }

    public List<ModeleTache> getTaches() { return taches; }
    public void setTaches(List<ModeleTache> taches) { this.taches = taches; }
}
