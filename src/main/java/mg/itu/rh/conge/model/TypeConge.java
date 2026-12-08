package mg.itu.rh.conge.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import mg.itu.rh.commun.AuditableEntity;

@Entity
@Table(name = "type_conge")
@Getter
@Setter
@NoArgsConstructor
public class TypeConge extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String code;

    @Column(nullable = false, length = 100)
    private String libelle;

    @Column(name = "deduit_solde", nullable = false)
    private Boolean deduitSolde;

    @Column(name = "auto_approbation", nullable = false)
    private Boolean autoApprobation;

    @Column(name = "preavis_jours")
    private Integer preavisJours;
}
