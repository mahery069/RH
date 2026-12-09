package mg.itu.rh.reception.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity(name = "ReceptionBonRetour")
@Table(name = "bon_retour")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class BonRetour {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "numero", nullable = false, unique = true, length = 30)
    private String numero;

    @Column(name = "id_br", nullable = false)
    private Long idBr;

    @Column(name = "id_fournisseur", nullable = false)
    private Long idFournisseur;

    @Column(name = "date_retour", nullable = false)
    private LocalDate dateRetour;

    @Enumerated(EnumType.STRING)
    @Column(name = "motif", nullable = false, length = 30)
    private MotifRetour motif;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut", nullable = false, length = 30)
    @Builder.Default
    private StatutBonRetour statut = StatutBonRetour.BROUILLON;

    @Column(name = "avoir_attendu", nullable = false)
    @Builder.Default
    private Boolean avoirAttendu = true;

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

    @OneToMany(mappedBy = "bonRetour", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<BonRetourLigne> lignes = new ArrayList<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_br", insertable = false, updatable = false)
    private BonReception bonReception;
}