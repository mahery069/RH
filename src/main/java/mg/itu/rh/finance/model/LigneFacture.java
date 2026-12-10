package mg.itu.rh.finance.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.Setter;
import mg.itu.rh.commun.AuditableEntity;

import java.math.BigDecimal;

@Entity(name = "LigneFactureFinance")
@Table(name = "ligne_facture")
@NoArgsConstructor
@Data
@EqualsAndHashCode(callSuper = false)
@Setter
public class LigneFacture extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_facture", nullable = false)
    private Facture facture;

    @Column(nullable = false, length = 100)
    private String designation;

    @Column(nullable = false)
    private Integer quantite;

    @Column(name = "prix_unitaire_ht", precision = 14, scale = 2)
    private BigDecimal prixUnitaireHt;

    @Column(name = "taux_tva", precision = 5, scale = 2)
    private BigDecimal tauxTva;

    @Column(name = "id_ligne_bon_commande")
    private Long idLigneBonCommande;

    @Column(name = "id_ligne_bon_reception")
    private Long idLigneBonReception;

    @Enumerated(EnumType.STRING)
    @Column(name = "resultat_match", length = 30)
    private ResultatMatch resultatMatch;

    public LigneFacture(String designation, Integer quantite, BigDecimal prixUnitaireHt, BigDecimal tauxTva) {
        this.designation = designation;
        this.quantite = quantite;
        this.prixUnitaireHt = prixUnitaireHt;
        this.tauxTva = tauxTva;
    }
}
