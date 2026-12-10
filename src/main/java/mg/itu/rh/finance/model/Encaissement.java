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
@Table(name = "encaissement")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Encaissement extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String numero;

    @Column(name = "id_client", nullable = false)
    private Long idClient;

    @Column(name = "date_encaissement", nullable = false)
    private LocalDate dateEncaissement;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal montant;

    @Column(name = "mode_paiement", nullable = false, length = 50)
    private String modePaiement;

    @Column(name = "reference_bancaire", length = 100)
    private String referenceBancaire;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutEncaissement statut = StatutEncaissement.SAISIE;

    public enum StatutEncaissement {
        SAISIE, VALIDE, ANNULE
    }
}
