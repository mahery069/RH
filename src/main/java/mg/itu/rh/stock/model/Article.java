package mg.itu.rh.stock.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;

import java.math.BigDecimal;

@Entity
@Table(name = "article")
@NoArgsConstructor
@Data
@EqualsAndHashCode(callSuper = false)
public class Article extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String code;

    @Column(nullable = false, length = 100)
    private String designation;

    @Column(length = 50)
    private String referenceFournisseur;

    @Column(name = "unite", length = 20)
    private String unite;

    @Column(name = "seuil_minimum")
    private Integer seuilMinimum;

    @Column(name = "seuil_maximum")
    private Integer seuilMaximum;

    @Column(name = "est_matiere_premiere", nullable = false)
    private boolean estMatierePremiere = false;

    @Column(name = "prix_unitaire_moyen", precision = 14, scale = 2)
    private BigDecimal prixUnitaireMoyen;

    @Column(name = "stock_disponible")
    private Integer stockDisponible = 0;

    @Column(name = "stock_quarantaine")
    private Integer stockQuarantaine = 0;

    @Column(name = "stock_reserve")
    private Integer stockReserve = 0;

    public Article(String code, String designation, String unite, boolean estMatierePremiere) {
        this.code = code;
        this.designation = designation;
        this.unite = unite;
        this.estMatierePremiere = estMatierePremiere;
    }

    public Integer stockTotal() {
        return stockDisponible + stockQuarantaine;
    }

    public boolean estEnRupture() {
        return seuilMinimum != null && stockDisponible < seuilMinimum;
    }
}
