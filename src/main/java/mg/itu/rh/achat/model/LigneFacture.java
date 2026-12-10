package mg.itu.rh.achat.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;

import java.math.BigDecimal;

@Entity(name = "LigneFactureAchat")
@Table(name = "ligne_facture")
@NoArgsConstructor
@Data
@EqualsAndHashCode(callSuper = false)
public class LigneFacture extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_facture", nullable = false)
    private Facture facture;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_ligne_bon_reception")
    private LigneBonReception ligneBonReception;

    @Column(nullable = false, length = 100)
    private String designation;

    @Column(nullable = false)
    private Integer quantite;

    @Column(name = "prix_unitaire", precision = 14, scale = 2)
    private BigDecimal prixUnitaire;

    @Column(name = "montant_ligne", precision = 14, scale = 2)
    private BigDecimal montantLigne;

    @Column(name = "taux_tva", precision = 5, scale = 2)
    private BigDecimal tauxTva = BigDecimal.ZERO;

    public LigneFacture(String designation, Integer quantite, BigDecimal prixUnitaire, BigDecimal montantLigne) {
        this.designation = designation;
        this.quantite = quantite;
        this.prixUnitaire = prixUnitaire;
        this.montantLigne = montantLigne;
    }
}
