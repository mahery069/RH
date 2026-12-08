package mg.itu.rh.besoin.model;

import jakarta.persistence.*;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;

import java.math.BigDecimal;

/** Un poste existe independamment de l'employe : il peut etre vacant, gele ou occupe. */
@Entity
@Table(name = "poste")
@NoArgsConstructor
public class Poste extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @Column(nullable = false, length = 150)
    private String intitule;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_departement", nullable = false)
    private Departement departement;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "salaire_min", precision = 14, scale = 2)
    private BigDecimal salaireMin;

    @Column(name = "salaire_max", precision = 14, scale = 2)
    private BigDecimal salaireMax;

    @Column(name = "effectif_autorise", nullable = false)
    private int effectifAutorise;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutPoste statut;

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getIntitule() { return intitule; }
    public void setIntitule(String intitule) { this.intitule = intitule; }

    public Departement getDepartement() { return departement; }
    public void setDepartement(Departement departement) { this.departement = departement; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public BigDecimal getSalaireMin() { return salaireMin; }
    public void setSalaireMin(BigDecimal salaireMin) { this.salaireMin = salaireMin; }

    public BigDecimal getSalaireMax() { return salaireMax; }
    public void setSalaireMax(BigDecimal salaireMax) { this.salaireMax = salaireMax; }

    public int getEffectifAutorise() { return effectifAutorise; }
    public void setEffectifAutorise(int effectifAutorise) { this.effectifAutorise = effectifAutorise; }

    public StatutPoste getStatut() { return statut; }
    public void setStatut(StatutPoste statut) { this.statut = statut; }
}
