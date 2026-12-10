package mg.itu.rh.finance.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "paiement")
@NoArgsConstructor
@Data
@EqualsAndHashCode(callSuper = false)
public class Paiement extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String reference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutPaiement statut;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_facture", nullable = false)
    private Facture facture;

    @Column(name = "montant", precision = 14, scale = 2)
    private BigDecimal montant;

    @Column(name = "date_paiement")
    private LocalDate datePaiement;

    @Column(name = "mode_paiement", length = 50)
    private String modePaiement;

    @Column(name = "reference_bancaire", length = 50)
    private String referenceBancaire;

    @Column(name = "commentaire", columnDefinition = "TEXT")
    private String commentaire;

    public Paiement(String reference, StatutPaiement statut, Facture facture, BigDecimal montant) {
        this.reference = reference;
        this.statut = statut;
        this.facture = facture;
        this.montant = montant;
    }
}
