package mg.itu.rh.dossier.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import mg.itu.rh.commun.AuditableEntity;
import mg.itu.rh.socle.model.Utilisateur;

import java.time.LocalDateTime;

@Entity
@Table(name = "acces_dossier_log")
@Getter
@Setter
@NoArgsConstructor
public class AccesDossierLog extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_utilisateur", nullable = false)
    private Utilisateur utilisateur;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_employe", nullable = false)
    private mg.itu.rh.contrat.model.Employe employe;

    @Column(length = 50)
    private String rubrique;

    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private Action action;

    @Column(name = "date_heure", nullable = false)
    private LocalDateTime dateHeure;

    public enum Action {
        LECTURE, MODIFICATION
    }
}
