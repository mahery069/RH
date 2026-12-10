package mg.itu.rh.stock.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;

import java.math.BigDecimal;

@Entity
@Table(name = "inventaire_ligne")
@NoArgsConstructor
@Data
@EqualsAndHashCode(callSuper = false)
public class LigneInventaire extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_inventaire", nullable = false)
    private Inventaire inventaire;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_article", nullable = false)
    private Article article;

    @Column(name = "id_emplacement")
    private Long idEmplacement;

    @Column(name = "qte_theorique", nullable = false, precision = 14, scale = 3)
    private BigDecimal quantiteTheorique;

    @Column(name = "qte_comptee", precision = 14, scale = 3)
    private BigDecimal quantiteComptee;

    @Column(precision = 14, scale = 3)
    private BigDecimal ecart;

    @Column(name = "valeur_ecart", precision = 14, scale = 2)
    private BigDecimal valeurEcart;

    @Column(columnDefinition = "TEXT")
    private String motif;
}
