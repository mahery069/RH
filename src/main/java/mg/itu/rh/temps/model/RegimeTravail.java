package mg.itu.rh.temps.model;

import jakarta.persistence.*;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;

import java.math.BigDecimal;

@Entity
@Table(name = "regime_travail")
@NoArgsConstructor
public class RegimeTravail extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String code;

    @Column(nullable = false, length = 100)
    private String libelle;

    @Column(name = "heures_par_jour", nullable = false, precision = 4, scale = 2)
    private BigDecimal heuresParJour;

    @Column(name = "heures_par_semaine", nullable = false, precision = 5, scale = 2)
    private BigDecimal heuresParSemaine;

    @Column(name = "tolerance_retard_minutes")
    private Integer toleranceRetardMinutes;

    @Column(nullable = false)
    private Boolean actif;

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getLibelle() { return libelle; }
    public void setLibelle(String libelle) { this.libelle = libelle; }

    public BigDecimal getHeuresParJour() { return heuresParJour; }
    public void setHeuresParJour(BigDecimal heuresParJour) { this.heuresParJour = heuresParJour; }

    public BigDecimal getHeuresParSemaine() { return heuresParSemaine; }
    public void setHeuresParSemaine(BigDecimal heuresParSemaine) { this.heuresParSemaine = heuresParSemaine; }

    public Integer getToleranceRetardMinutes() { return toleranceRetardMinutes; }
    public void setToleranceRetardMinutes(Integer toleranceRetardMinutes) { this.toleranceRetardMinutes = toleranceRetardMinutes; }

    public Boolean getActif() { return actif; }
    public void setActif(Boolean actif) { this.actif = actif; }
}
