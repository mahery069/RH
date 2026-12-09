package mg.itu.rh.finance.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;
import mg.itu.rh.achat.model.BonCommande;
import mg.itu.rh.dossier.model.Fournisseur;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity(name = "FactureFinance")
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

    @Column(name = "numero_facture_fournisseur", length = 50)
    private String numeroFactureFournisseur;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutFacture statut;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_bon_commande")
    private BonCommande bonCommande;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_fournisseur", nullable = false)
    private Fournisseur fournisseur;

    @Column(name = "date_facture")
    private LocalDate dateFacture;

    @Column(name = "date_reception")
    private LocalDate dateReception;

    @Column(name = "date_echeance")
    private LocalDate dateEcheance;

    @Column(name = "montant_ht", precision = 14, scale = 2)
    private BigDecimal montantHt;

    @Column(name = "taux_tva", precision = 5, scale = 2)
    private BigDecimal tauxTva;

    @Column(name = "montant_tva", precision = 14, scale = 2)
    private BigDecimal montantTva;

    @Column(name = "montant_ttc", precision = 14, scale = 2)
    private BigDecimal montantTtc;

    @Column(name = "montant_paye", precision = 14, scale = 2)
    private BigDecimal montantPaye = BigDecimal.ZERO;

    @Column(name = "motif_blocage", columnDefinition = "TEXT")
    private String motifBlocage;

    @OneToMany(mappedBy = "facture", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<LigneFacture> lignes = new ArrayList<>();

    @OneToMany(mappedBy = "facture", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Paiement> paiements = new ArrayList<>();

    public Facture(String reference, StatutFacture statut, Fournisseur fournisseur) {
        this.reference = reference;
        this.statut = statut;
        this.fournisseur = fournisseur;
        this.dateReception = LocalDate.now();
    }

    public void calculerTotaux() {
        montantHt = lignes.stream()
            .map(l -> l.getPrixUnitaireHt().multiply(BigDecimal.valueOf(l.getQuantite())))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        if (tauxTva != null) {
            montantTva = montantHt.multiply(tauxTva).divide(BigDecimal.valueOf(100));
        }
        montantTtc = montantHt.add(montantTva != null ? montantTva : BigDecimal.ZERO);
    }

    public BigDecimal getResteAPayer() {
        return montantTtc.subtract(montantPaye);
    }
}
