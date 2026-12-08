package mg.itu.rh.dossier.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import mg.itu.rh.commun.AuditableEntity;

@Entity
@Table(name = "contact_urgence")
@Getter
@Setter
@NoArgsConstructor
public class ContactUrgence extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_employe", nullable = false)
    private mg.itu.rh.contrat.model.Employe employe;

    @Column(nullable = false, length = 100)
    private String nom;

    @Column(name = "lien_parente", nullable = false, length = 50)
    private String lienParente;

    @Column(nullable = false, length = 20)
    private String telephone;

    @Column(nullable = false)
    private Integer ordre;
}
