package mg.itu.rh.achat.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity(name = "FactureAchat")
@Table(name = "facture")
@NoArgsConstructor
@Data
@EqualsAndHashCode(callSuper = false)
public class Facture extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String reference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutFacture statut;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_bon_reception")
    private BonReception bonReception;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_bon_commande")
    private BonCommande bonCommande;

    @Column(name = "date_facture", nullable = false)
    private LocalDate dateFacture;

    @Column(name = "numero_facture_fournisseur", length = 50)
    private String numeroFactureFournisseur;

    @Column(name = "montant_ht", precision = 14, scale = 2)
    private BigDecimal montantHT;

    @Column(name = "montant_ttc", precision = 14, scale = 2)
    private BigDecimal montantTTC;

    @Column(name = "taux_tva", precision = 5, scale = 2)
    private BigDecimal tauxTva = BigDecimal.ZERO;

    @Column(name = "date_validation")
    private LocalDate dateValidation;

    @Column(name = "date_paiement")
    private LocalDate datePaiement;

    @Column(name = "motif_rejet", columnDefinition = "TEXT")
    private String motifRejet;

    @OneToMany(mappedBy = "facture", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<LigneFacture> lignes = new ArrayList<>();

    public Facture(String reference, StatutFacture statut, LocalDate dateFacture, BigDecimal montantTTC) {
        this.reference = reference;
        this.statut = statut;
        this.dateFacture = dateFacture;
        this.montantTTC = montantTTC;
    }
}
