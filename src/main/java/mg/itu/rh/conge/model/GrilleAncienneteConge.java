package mg.itu.rh.conge.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import mg.itu.rh.commun.AuditableEntity;

import java.math.BigDecimal;

@Entity
@Table(name = "grille_anciennete_conge")
@Getter
@Setter
@NoArgsConstructor
public class GrilleAncienneteConge extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_type_conge", nullable = false)
    private TypeConge typeConge;

    @Column(name = "anciennete_annees", nullable = false)
    private Integer ancienneteAnnees;

    @Column(name = "jours_supplementaires", nullable = false, precision = 5, scale = 2)
    private BigDecimal joursSupplementaires;
}
