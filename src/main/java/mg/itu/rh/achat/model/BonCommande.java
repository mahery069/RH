package mg.itu.rh.achat.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.Setter;
import mg.itu.rh.commun.AuditableEntity;
import mg.itu.rh.dossier.model.Fournisseur;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "bon_commande")
@NoArgsConstructor
@Data
@EqualsAndHashCode(callSuper = false)
@Setter
public class BonCommande extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String reference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutBonCommande statut;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_demande_achat")
    private DemandeAchat demandeAchat;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_fournisseur", nullable = false)
    private Fournisseur fournisseur;

    @Column(name = "date_commande", nullable = false)
    private LocalDate dateCommande;

    @Column(name = "date_livraison_prevue")
    private LocalDate dateLivraisonPrevie;

    @Column(name = "montant_total", precision = 14, scale = 2)
    private BigDecimal montantTotal;

    @Column(name = "version", nullable = false)
    private Integer version = 1;

    @Column(name = "reference_avenant", length = 30)
    private String referenceAvenant;

    @Column(name = "id_bc_origine")
    private Long idBcOrigine;

    @Column(name = "id_proforma")
    private Long idProforma;

    @Column(name = "delai_paiement_j")
    private Integer delaiPaiementJ;

    @Column(length = 2000)
    private String conditions;

    @Column(name = "montant_ht", precision = 14, scale = 2)
    private BigDecimal montantHt;

    @Column(name = "montant_tva", precision = 14, scale = 2)
    private BigDecimal montantTva;

    @Column(name = "montant_ttc", precision = 14, scale = 2)
    private BigDecimal montantTtc;

    // Version courante d'un BC. Une ancienne version reste en lecture seule.
    @Column(name = "version_courante", nullable = false, columnDefinition = "boolean default true")
    private boolean versionCourante = true;

    @OneToMany(mappedBy = "bonCommande", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<LigneBonCommande> lignes = new ArrayList<>();

    public BonCommande(String reference, StatutBonCommande statut, DemandeAchat demandeAchat, 
                      Fournisseur fournisseur, LocalDate dateCommande) {
        this.reference = reference;
        this.statut = statut;
        this.demandeAchat = demandeAchat;
        this.fournisseur = fournisseur;
        this.dateCommande = dateCommande;
    }

    public void addLigne(LigneBonCommande ligne) {
        lignes.add(ligne);
        ligne.setBonCommande(this);
        recalculerMontantTotal();
    }

    private void recalculerMontantTotal() {
        montantTotal = lignes.stream()
            .map(l -> l.getPrixUnitaire().multiply(BigDecimal.valueOf(l.getQuantite())))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
