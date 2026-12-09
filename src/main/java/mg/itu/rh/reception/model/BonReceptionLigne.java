package mg.itu.rh.reception.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.AssertTrue;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "bon_reception_ligne")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class BonReceptionLigne {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "id_br", nullable = false)
    private Long idBr;

    @Column(name = "id_bc_ligne", nullable = false)
    private Long idBcLigne;

    @Column(name = "qte_livree", nullable = false, precision = 14, scale = 3)
    private BigDecimal qteLivree;

    @Column(name = "qte_acceptee", nullable = false, precision = 14, scale = 3)
    @Builder.Default
    private BigDecimal qteAcceptee = BigDecimal.ZERO;

    @Column(name = "qte_refusee", nullable = false, precision = 14, scale = 3)
    @Builder.Default
    private BigDecimal qteRefusee = BigDecimal.ZERO;

    @Column(name = "qte_quarantaine", nullable = false, precision = 14, scale = 3)
    @Builder.Default
    private BigDecimal qteQuarantaine = BigDecimal.ZERO;

    @Column(name = "qte_surplus", nullable = false, precision = 14, scale = 3)
    @Builder.Default
    private BigDecimal qteSurplus = BigDecimal.ZERO;

    @Column(name = "motif_ecart", columnDefinition = "TEXT")
    private String motifEcart;

    @Column(name = "lot", length = 60)
    private String lot;

    @Column(name = "date_peremption")
    private LocalDate datePeremption;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_br", insertable = false, updatable = false)
    private BonReception bonReception;

    /** Vérifie que la somme des quantités = qte_livree */
    @AssertTrue(message = "La somme des quantités (acceptée + refusée + quarantaine + surplus) doit être égale à la quantité livrée")
    public boolean isQuantitesCoherentes() {
        if (qteLivree == null) return true;
        BigDecimal somme = BigDecimal.ZERO
            .add(qteAcceptee == null ? BigDecimal.ZERO : qteAcceptee)
            .add(qteRefusee == null ? BigDecimal.ZERO : qteRefusee)
            .add(qteQuarantaine == null ? BigDecimal.ZERO : qteQuarantaine)
            .add(qteSurplus == null ? BigDecimal.ZERO : qteSurplus);
        return qteLivree.compareTo(somme) == 0;
    }
}