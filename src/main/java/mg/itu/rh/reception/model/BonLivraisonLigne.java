package mg.itu.rh.reception.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "bon_livraison_ligne")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class BonLivraisonLigne {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "id_bl", nullable = false)
    private Long idBl;

    @Column(name = "id_bc_ligne", nullable = false)
    private Long idBcLigne;

    @Column(name = "qte_livree", nullable = false, precision = 14, scale = 3)
    private BigDecimal qteLivree;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_bl", insertable = false, updatable = false)
    private BonLivraison bonLivraison;
}