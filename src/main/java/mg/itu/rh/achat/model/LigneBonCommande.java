package mg.itu.rh.achat.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.Setter;
import mg.itu.rh.commun.AuditableEntity;

import java.math.BigDecimal;

@Entity
@Table(name = "ligne_bon_commande")
@NoArgsConstructor
@Data
@EqualsAndHashCode(callSuper = false)
@Setter
public class LigneBonCommande extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_bon_commande", nullable = false)
    private BonCommande bonCommande;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_ligne_demande_achat")
    private LigneDemandeAchat ligneDemandeAchat;

    @Column(name = "id_article")
    private Long idArticle;

    @Column(name = "id_da_ligne")
    private Long idDaLigne;

    @Column(name = "taux_tva", precision = 5, scale = 2)
    private BigDecimal tauxTva;

    @Column(nullable = false, length = 100)
    private String designation;

    @Column(nullable = false)
    private Integer quantite;

    @Column(name = "prix_unitaire", precision = 14, scale = 2)
    private BigDecimal prixUnitaire;

    @Column(name = "quantite_livree")
    private Integer quantiteLivree = 0;

    @Column(name = "quantite_facturee")
    private Integer quantiteFacturee = 0;

    public LigneBonCommande(String designation, Integer quantite, BigDecimal prixUnitaire) {
        this.designation = designation;
        this.quantite = quantite;
        this.prixUnitaire = prixUnitaire;
    }
}
