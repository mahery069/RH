package mg.itu.rh.reception.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity(name = "ReceptionBonReception")
@Table(name = "bon_reception")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class BonReception {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "numero", nullable = false, unique = true, length = 30)
    private String numero;

    @Column(name = "id_bl", nullable = false)
    private Long idBl;

    @Column(name = "id_bc", nullable = false)
    private Long idBc;

    @Column(name = "id_depot", nullable = false)
    private Long idDepot;

    @Column(name = "date_reception", nullable = false)
    private LocalDate dateReception;

    @Column(name = "id_receptionnaire", nullable = false)
    private Long idReceptionnaire;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut", nullable = false, length = 30)
    @Builder.Default
    private StatutBonReception statut = StatutBonReception.BROUILLON;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "created_by")
    private Long createdBy;

    @Column(name = "updated_by")
    private Long updatedBy;

    @OneToMany(mappedBy = "bonReception", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<BonReceptionLigne> lignes = new ArrayList<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_bl", insertable = false, updatable = false)
    private BonLivraison bonLivraison;
}