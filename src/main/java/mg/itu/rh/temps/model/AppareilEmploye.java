package mg.itu.rh.temps.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import mg.itu.rh.commun.AuditableEntity;

import java.time.LocalDateTime;

@Entity
@Table(name = "appareil_employe")
@Getter
@Setter
@NoArgsConstructor
public class AppareilEmploye extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_employe", nullable = false)
    private mg.itu.rh.contrat.model.Employe employe;

    @Column(name = "identifiant_hash", nullable = false, length = 100)
    private String identifiantHash;

    @Column(name = "nom_appareil", length = 100)
    private String nomAppareil;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Plateforme plateforme;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Statut statut;

    @Column(name = "date_enregistrement")
    private LocalDateTime dateEnregistrement;

    public enum Plateforme {
        ANDROID, IOS, NAVIGATEUR
    }

    public enum Statut {
        ACTIF, EN_ATTENTE, REVOQUE
    }
}
