package mg.itu.rh.socle.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;

@Entity
@Table(name = "compteur_numerotation")
@NoArgsConstructor
@Data
@EqualsAndHashCode(callSuper = false)
public class CompteurNumerotation extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 10)
    private String prefixe;

    @Column(nullable = false)
    private Integer annee;

    @Column(nullable = false)
    private Integer dernierNumero;
}
