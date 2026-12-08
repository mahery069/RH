package mg.itu.rh.assistant.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "appel_ia")
@Getter
@Setter
@NoArgsConstructor
public class AppelIa {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_utilisateur", nullable = false)
    private mg.itu.rh.socle.model.Utilisateur utilisateur;

    @Column(nullable = false, length = 100)
    private String fonctionnalite;

    @Column(name = "duree_ms", nullable = false)
    private long dureeMs;

    @Column(name = "tokens_entree")
    private Integer tokensEntree;

    @Column(name = "tokens_sortie")
    private Integer tokensSortie;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Statut statut;

    @Column(name = "date_heure", nullable = false)
    private LocalDateTime dateHeure;

    public enum Statut {
        OK, ERREUR, TIMEOUT, CIRCUIT_OUVERT, REFUSE
    }
}
