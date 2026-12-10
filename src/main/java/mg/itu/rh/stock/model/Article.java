package mg.itu.rh.stock.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;
import org.hibernate.annotations.Formula;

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

    @Column(name = "libelle", nullable = false, length = 200)
    private String designation;

    @Column(name = "code_barre", length = 100)
    private String codeBarre;

    @Column(length = 100)
    private String categorie;

    @Column(nullable = false, length = 30)
    private String type;

    @Column(nullable = false, length = 30)
    private String unite;

    @Column(name = "stock_min", precision = 14, scale = 3)
    private BigDecimal seuilMinimum;

    @Column(name = "stock_max", precision = 14, scale = 3)
    private BigDecimal seuilMaximum;

    @Column(name = "prix_vente", precision = 14, scale = 2)
    private BigDecimal prixVente;

    @Column(name = "taux_tva", nullable = false, precision = 5, scale = 2)
    private BigDecimal tauxTva = BigDecimal.ZERO;

    @Column(nullable = false)
    private boolean actif = true;

    @Formula("(COALESCE((SELECT SUM(v.quantite_disponible) FROM vue_stock_disponible v WHERE v.id_article = id), 0))")
    private BigDecimal stockDisponible;

    @Formula("(COALESCE((SELECT SUM(v.quantite_quarantaine) FROM vue_stock_disponible v WHERE v.id_article = id), 0))")
    private BigDecimal stockQuarantaine;

    @Formula("(COALESCE((SELECT SUM(v.quantite_reservee) FROM vue_stock_disponible v WHERE v.id_article = id), 0))")
    private BigDecimal stockReserve;

    @Formula("(SELECT sv.cump FROM stock_valorisation sv WHERE sv.id_article = id)")
    private BigDecimal prixUnitaireMoyen;

    public Article(String code, String designation, String unite, boolean estMatierePremiere) {
        this.code = code;
        this.designation = designation;
        this.unite = unite;
        setEstMatierePremiere(estMatierePremiere);
        this.tauxTva = BigDecimal.ZERO;
        this.actif = true;
    }

    @Transient
    public boolean isEstMatierePremiere() {
        return "MATIERE_PREMIERE".equals(type);
    }

    public void setEstMatierePremiere(boolean estMatierePremiere) {
        if (estMatierePremiere) {
            type = "MATIERE_PREMIERE";
        } else if (type == null || "MATIERE_PREMIERE".equals(type)) {
            type = "FOURNITURE";
        }
    }

    @Transient
    public String getReferenceFournisseur() {
        return codeBarre;
    }

    public void setReferenceFournisseur(String referenceFournisseur) {
        this.codeBarre = referenceFournisseur;
    }

    public BigDecimal stockTotal() {
        return valeurOuZero(stockDisponible).add(valeurOuZero(stockQuarantaine));
    }

    public boolean estEnRupture() {
        return seuilMinimum != null && valeurOuZero(stockDisponible).compareTo(seuilMinimum) < 0;
    }

    private static BigDecimal valeurOuZero(BigDecimal valeur) {
        return valeur == null ? BigDecimal.ZERO : valeur;
    }
}
