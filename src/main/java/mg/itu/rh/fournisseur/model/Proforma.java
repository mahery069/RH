package mg.itu.rh.fournisseur.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import mg.itu.rh.commun.AuditableEntity;
import mg.itu.rh.dossier.model.Fournisseur;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "proforma")
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class Proforma extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "reference_fournisseur", length = 100)
    private String referenceFournisseur;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "consultation_id", nullable = false)
    @ToString.Exclude @EqualsAndHashCode.Exclude
    private Consultation consultation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fournisseur_id", nullable = false)
    @ToString.Exclude @EqualsAndHashCode.Exclude
    private Fournisseur fournisseur;

    @Column(name = "date_offre")
    private LocalDate dateOffre;

    @Column(name = "validite_jusqu_au")
    private LocalDate validiteJusquAu;

    @Column(name = "delai_livraison_j")
    private Integer delaiLivraisonJ;

    @Column(name = "date_livraison_prevue")
    private LocalDate dateLivraisonPrevue;

    @Column(name = "delai_paiement_j")
    private Integer delaiPaiementJ;

    @Column(length = 2000)
    private String conditions;

    @Column(name = "montant_ht", precision = 14, scale = 2)
    private BigDecimal montantHt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutProforma statut = StatutProforma.RECUE;

    @OneToMany(mappedBy = "proforma", cascade = CascadeType.ALL, orphanRemoval = true)
    @ToString.Exclude @EqualsAndHashCode.Exclude
    private List<ProformaLigne> lignes = new ArrayList<>();

    public boolean estExpire() {
        return validiteJusquAu != null && validiteJusquAu.isBefore(LocalDate.now());
    }

    public BigDecimal montantTtc() {
        return lignes.stream()
                .map(l -> {
                    BigDecimal ht = l.getQuantite().multiply(l.getPrixUnitaire());
                    BigDecimal taux = l.getTauxTva() == null ? BigDecimal.ZERO : l.getTauxTva();
                    return ht.add(ht.multiply(taux).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP));
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }
}
