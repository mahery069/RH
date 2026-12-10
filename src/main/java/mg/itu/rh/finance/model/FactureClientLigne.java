package mg.itu.rh.finance.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Entity
@Table(name = "facture_client_ligne")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FactureClientLigne {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "id_facture_client", nullable = false)
    private Long idFactureClient;

    @Column(name = "id_livraison_ligne")
    private Long idLivraisonLigne;

    @Column(nullable = false)
    private String designation;

    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal quantite;

    @Column(name = "prix_unitaire_ht", nullable = false, precision = 14, scale = 2)
    private BigDecimal prixUnitaireHt;

    @Column(name = "taux_tva", nullable = false, precision = 5, scale = 2)
    private BigDecimal tauxTva;

    @Column(name = "montant_ht", nullable = false, precision = 14, scale = 2)
    private BigDecimal montantHt;

    @Column(name = "montant_tva", nullable = false, precision = 14, scale = 2)
    private BigDecimal montantTva;

    @Column(name = "montant_ttc", nullable = false, precision = 14, scale = 2)
    private BigDecimal montantTtc;
}
