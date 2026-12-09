package mg.itu.rh.reception.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "bon_retour_ligne")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class BonRetourLigne {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "id_bon_retour", nullable = false)
    private Long idBonRetour;

    @Column(name = "id_bc_ligne", nullable = false)
    private Long idBcLigne;

    @Column(name = "quantite", nullable = false, precision = 14, scale = 3)
    private BigDecimal quantite;

    @Enumerated(EnumType.STRING)
    @Column(name = "motif", nullable = false, length = 30)
    private MotifRetour motif;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_bon_retour", insertable = false, updatable = false)
    private BonRetour bonRetour;
}