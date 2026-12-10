package mg.itu.rh.finance.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.Setter;
import mg.itu.rh.commun.AuditableEntity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "avoir_fournisseur")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Setter
public class AvoirFournisseur extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String numero;

    @Column(name = "id_fournisseur", nullable = false)
    private Long idFournisseur;

    @Column(name = "id_bon_retour")
    private Long idBonRetour;

    @Column(name = "id_reclamation")
    private Long idReclamation;

    @Column(name = "montant_ht", nullable = false, precision = 14, scale = 2)
    private BigDecimal montantHt;

    @Column(name = "taux_tva", nullable = false, precision = 5, scale = 2)
    private BigDecimal tauxTva;

    @Column(name = "montant_tva", nullable = false, precision = 14, scale = 2)
    private BigDecimal montantTva;

    @Column(name = "montant_ttc", nullable = false, precision = 14, scale = 2)
    private BigDecimal montantTtc;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutAvoir statut = StatutAvoir.SAISIE;

    @Column(columnDefinition = "TEXT")
    private String motif;

    @Column(name = "id_facture_imputee")
    private Long idFactureImputee;

    public enum StatutAvoir {
        SAISIE, IMPUTE, ANNULE
    }
}
