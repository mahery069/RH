package mg.itu.rh.conge.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import mg.itu.rh.commun.AuditableEntity;

import java.math.BigDecimal;

@Entity
@Table(name = "droit_conge", uniqueConstraints = @UniqueConstraint(columnNames = {"id_type_contrat", "id_type_conge"}))
@Getter
@Setter
@NoArgsConstructor
public class DroitConge extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_type_contrat", nullable = false)
    private mg.itu.rh.contrat.model.TypeContrat typeContrat;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_type_conge", nullable = false)
    private TypeConge typeConge;

    @Column(name = "jours_par_periode", nullable = false, precision = 5, scale = 2)
    private BigDecimal joursPerPeriode;
}
