package mg.itu.rh.finance.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "facture_client")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FactureClient extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String numero;

    @Column(name = "id_client", nullable = false)
    private Long idClient;

    @Column(name = "id_livraison")
    private Long idLivraison;

    @Column(name = "date_facture", nullable = false)
    private LocalDate dateFacture;

    @Column(name = "date_echeance")
    private LocalDate dateEcheance;

    @Column(name = "montant_ht", nullable = false, precision = 14, scale = 2)
    private BigDecimal montantHt;

    @Column(name = "montant_tva", nullable = false, precision = 14, scale = 2)
    private BigDecimal montantTva;

    @Column(name = "montant_ttc", nullable = false, precision = 14, scale = 2)
    private BigDecimal montantTtc;

    @Column(name = "montant_paye", nullable = false, precision = 14, scale = 2)
    private BigDecimal montantPaye = BigDecimal.ZERO;

    @Column(name = "reste_a_payer", nullable = false, precision = 14, scale = 2)
    private BigDecimal resteAPayer;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutFactureClient statut = StatutFactureClient.SAISIE;

    @Column(columnDefinition = "TEXT")
    private String motifBlocage;

    public enum StatutFactureClient {
        SAISIE, EMISE, PARTIELLEMENT_PAYEE, SOLDEE, ANNULEE
    }
}
