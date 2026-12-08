package mg.itu.rh.temps.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import mg.itu.rh.commun.AuditableEntity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "pointage")
@Getter
@Setter
@NoArgsConstructor
public class Pointage extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_employe", nullable = false)
    private mg.itu.rh.contrat.model.Employe employe;

    @Column(name = "date_pointage", nullable = false)
    private LocalDate datePointage;

    @Column(name = "heure_entree", nullable = false)
    private LocalTime heureEntree;

    @Column(name = "heure_sortie")
    private LocalTime heureSortie;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Source source;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Mode mode;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_site")
    private SiteTravail site;

    @Column(name = "distance_m", precision = 10, scale = 2)
    private BigDecimal distanceM;

    @Column(name = "precision_m", precision = 10, scale = 2)
    private BigDecimal precisionM;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_appareil")
    private AppareilEmploye appareil;

    @Column(name = "a_verifier", nullable = false)
    private Boolean aVerifier;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Statut statut;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_saisi_par")
    private mg.itu.rh.socle.model.Utilisateur saisiPar;

    @Column(columnDefinition = "TEXT")
    private String commentaire;

    public enum Source {
        MANUEL, IMPORT, BORNE
    }

    public enum Mode {
        QR, GPS, MANUEL
    }

    public enum Statut {
        SAISI, VALIDE, ANOMALIE, CORRIGE
    }
}
