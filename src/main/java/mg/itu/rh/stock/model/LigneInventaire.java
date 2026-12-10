package mg.itu.rh.stock.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;

@Entity
@Table(name = "ligne_inventaire")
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

    @Column(name = "stock_theorique", nullable = false)
    private Integer stockTheorique;

    @Column(name = "stock_compte", nullable = false)
    private Integer stockCompte;

    @Column(name = "ecart")
    private Integer ecart;

    @Column(name = "est_valide")
    private boolean estValide = false;

    @Column(name = "commentaire", columnDefinition = "TEXT")
    private String commentaire;

    public LigneInventaire(Inventaire inventaire, Article article, Integer stockTheorique, Integer stockCompte) {
        this.inventaire = inventaire;
        this.article = article;
        this.stockTheorique = stockTheorique;
        this.stockCompte = stockCompte;
        this.ecart = stockCompte - stockTheorique;
    }
}
