package mg.itu.rh.fournisseur.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import mg.itu.rh.commun.AuditableEntity;
import mg.itu.rh.dossier.model.Fournisseur;

import java.math.BigDecimal;

@Entity
@Table(name = "fournisseur_article",
       uniqueConstraints = @UniqueConstraint(columnNames = {"fournisseur_id", "id_article"}))
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class FournisseurArticle extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fournisseur_id", nullable = false)
    @ToString.Exclude @EqualsAndHashCode.Exclude
    private Fournisseur fournisseur;

    @Column(name = "id_article", nullable = false)
    private Long idArticle;

    @Column(name = "dernier_prix", precision = 14, scale = 2)
    private BigDecimal dernierPrix;

    @Column(name = "delai_livraison_moyen_j")
    private Integer delaiLivraisonMoyenJ;
}
