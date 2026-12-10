package mg.itu.rh.finance.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Entity
@Table(name = "encaissement_affectation")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EncaissementAffectation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "id_encaissement", nullable = false)
    private Long idEncaissement;

    @Column(name = "id_facture_client", nullable = false)
    private Long idFactureClient;

    @Column(name = "montant_affecte", nullable = false, precision = 14, scale = 2)
    private BigDecimal montantAffecte;
}
