package mg.itu.rh.contrat.model;

import jakarta.persistence.*;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;

@Entity
@Table(name = "modele_tache")
@NoArgsConstructor
public class ModeleTache extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_modele_onboarding", nullable = false)
    private ModeleOnboarding modeleOnboarding;

    @Column(nullable = false)
    private Integer ordre;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CategorieTache categorie;

    @Column(nullable = false, length = 200)
    private String libelle;

    @Column(nullable = false)
    private Boolean obligatoire;

    @Column(length = 100)
    private String responsable;

    @Column
    private Integer delaiJours;

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public ModeleOnboarding getModeleOnboarding() { return modeleOnboarding; }
    public void setModeleOnboarding(ModeleOnboarding modeleOnboarding) { this.modeleOnboarding = modeleOnboarding; }

    public Integer getOrdre() { return ordre; }
    public void setOrdre(Integer ordre) { this.ordre = ordre; }

    public CategorieTache getCategorie() { return categorie; }
    public void setCategorie(CategorieTache categorie) { this.categorie = categorie; }

    public String getLibelle() { return libelle; }
    public void setLibelle(String libelle) { this.libelle = libelle; }

    public Boolean getObligatoire() { return obligatoire; }
    public void setObligatoire(Boolean obligatoire) { this.obligatoire = obligatoire; }

    public String getResponsable() { return responsable; }
    public void setResponsable(String responsable) { this.responsable = responsable; }

    public Integer getDelaiJours() { return delaiJours; }
    public void setDelaiJours(Integer delaiJours) { this.delaiJours = delaiJours; }
}
