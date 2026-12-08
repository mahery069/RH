package mg.itu.rh.temps.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import mg.itu.rh.commun.AuditableEntity;

import java.time.LocalDateTime;

@Entity
@Table(name = "cloture_temps", uniqueConstraints = @UniqueConstraint(columnNames = {"annee", "mois"}))
@Getter
@Setter
@NoArgsConstructor
public class ClotureTemps extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Integer annee;

    @Column(nullable = false)
    private Integer mois;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Statut statut;

    @Column(name = "date_cloture")
    private LocalDateTime dateCloture;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_cloture_par")
    private mg.itu.rh.socle.model.Utilisateur cloturePar;

    public enum Statut {
        OUVERT, CLOTURE
    }
}
