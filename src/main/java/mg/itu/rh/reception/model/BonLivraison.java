package mg.itu.rh.reception.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "bon_livraison")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class BonLivraison {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "numero_bl_fournisseur", nullable = false, length = 60)
    private String numeroBlFournisseur;

    @Column(name = "id_bc", nullable = false)
    private Long idBc;

    @Column(name = "id_fournisseur", nullable = false)
    private Long idFournisseur;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_fournisseur", insertable = false, updatable = false)
    private mg.itu.rh.dossier.model.Fournisseur fournisseur;

    @Column(name = "date_livraison", nullable = false)
    private LocalDate dateLivraison;

    @Column(name = "livreur_nom", length = 150)
    private String livreurNom;

    @Column(name = "id_signature_livreur")
    private Long idSignatureLivreur;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut", nullable = false, length = 30)
    @Builder.Default
    private StatutBonLivraison statut = StatutBonLivraison.SAISI;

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
}