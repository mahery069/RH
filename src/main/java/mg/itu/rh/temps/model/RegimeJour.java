package mg.itu.rh.temps.model;

import jakarta.persistence.*;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;

import java.time.LocalTime;

@Entity
@Table(name = "regime_jour", uniqueConstraints = @UniqueConstraint(columnNames = {"id_regime", "jour_semaine"}))
@NoArgsConstructor
public class RegimeJour extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_regime", nullable = false)
    private RegimeTravail regime;

    @Column(name = "jour_semaine", nullable = false)
    private Integer jourSemaine;

    @Column(name = "heure_debut", nullable = false)
    private LocalTime heureDebut;

    @Column(name = "heure_fin", nullable = false)
    private LocalTime heureFin;

    @Column(name = "pause_minutes")
    private Integer pauseMinutes;

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public RegimeTravail getRegime() { return regime; }
    public void setRegime(RegimeTravail regime) { this.regime = regime; }

    public Integer getJourSemaine() { return jourSemaine; }
    public void setJourSemaine(Integer jourSemaine) { this.jourSemaine = jourSemaine; }

    public LocalTime getHeureDebut() { return heureDebut; }
    public void setHeureDebut(LocalTime heureDebut) { this.heureDebut = heureDebut; }

    public LocalTime getHeureFin() { return heureFin; }
    public void setHeureFin(LocalTime heureFin) { this.heureFin = heureFin; }

    public Integer getPauseMinutes() { return pauseMinutes; }
    public void setPauseMinutes(Integer pauseMinutes) { this.pauseMinutes = pauseMinutes; }
}
