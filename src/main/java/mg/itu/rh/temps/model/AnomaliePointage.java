package mg.itu.rh.temps.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import mg.itu.rh.commun.AuditableEntity;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "anomalie_pointage")
@Getter
@Setter
@NoArgsConstructor
public class AnomaliePointage extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_employe", nullable = false)
    private mg.itu.rh.contrat.model.Employe employe;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_pointage")
    private Pointage pointage;

    @Column(nullable = false)
    private LocalDate date;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private TypeAnomalie type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Statut statut;

    @Column(name = "date_detection", nullable = false)
    private LocalDateTime dateDetection;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_traitant")
    private mg.itu.rh.socle.model.Utilisateur traitant;

    @Column(columnDefinition = "TEXT")
    private String commentaire;

    public enum TypeAnomalie {
        ENTREE_SANS_SORTIE, SORTIE_SANS_ENTREE, CHEVAUCHEMENT, DUREE_EXCESSIVE,
        POINTAGE_JOUR_REPOS, ABSENCE_NON_JUSTIFIEE, HORS_ZONE, APPAREIL_INCONNU, SCAN_TROP_RAPIDE,
        AUTO_CLOTURE_SORTIE_OUBLIEE, RETARD_RECURRENT
    }

    public enum Statut {
        OUVERTE, CORRIGEE, IGNOREE
    }
}
