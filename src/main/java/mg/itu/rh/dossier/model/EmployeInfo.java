package mg.itu.rh.dossier.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import mg.itu.rh.commun.AuditableEntity;

@Entity
@Table(name = "employe_info")
@Getter
@Setter
@NoArgsConstructor
public class EmployeInfo extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_employe", nullable = false, unique = true)
    private mg.itu.rh.contrat.model.Employe employe;

    @Column(length = 50)
    private String situationFamiliale;

    private Integer nombreEnfants;

    @Column(length = 100)
    private String nationalite;

    @Column(name = "numero_piece_identite", length = 50)
    private String numeroPieceIdentite;

    @Column(columnDefinition = "TEXT")
    private String adresse;

    @Column(length = 100)
    private String ville;

    @Column(length = 20)
    private String telephone;

    @Column(name = "email_perso", length = 150)
    private String emailPerso;
}
