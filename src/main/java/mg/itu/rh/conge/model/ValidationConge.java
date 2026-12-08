package mg.itu.rh.conge.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "validation_conge")
@Getter
@Setter
@NoArgsConstructor
public class ValidationConge {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_demande", nullable = false)
    private DemandeConge demande;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Etape etape;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_validateur", nullable = false)
    private mg.itu.rh.socle.model.Utilisateur validateur;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Decision decision;

    @Column(nullable = false)
    private Boolean automatique;

    @Column(columnDefinition = "TEXT")
    private String commentaire;

    @Column(name = "date_decision", nullable = false)
    private Instant dateDecision;

    @Column(nullable = false)
    private Instant createdAt;

    public enum Etape {
        MANAGER, RH
    }

    public enum Decision {
        EN_ATTENTE, APPROUVEE, REFUSEE
    }
}
