package mg.itu.rh.socle.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;

import java.math.BigDecimal;

@Entity
@Table(name = "regle_approbation")
@NoArgsConstructor
@Data
@EqualsAndHashCode(callSuper = false)
public class RegleApprobation extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 20)
    private String typeDocument; // DA, BC, FACTURE

    @Column(nullable = false)
    private Integer niveau;

    @Column(precision = 14, scale = 2)
    private BigDecimal montantMin;

    @Column(precision = 14, scale = 2)
    private BigDecimal montantMax;

    @Column(nullable = false, length = 50)
    private String roleRequis;

    @Column(nullable = false)
    private boolean cumulatif = false;
}
