package mg.itu.rh.reception.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "reclamation")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Reclamation {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "numero", nullable = false, unique = true, length = 30)
    private String numero;

    @Column(name = "id_bc", nullable = false)
    private Long idBc;

    @Column(name = "id_bc_ligne", nullable = false)
    private Long idBcLigne;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 30)
    private TypeReclamation type;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "quantite_concernee", nullable = false, precision = 14, scale = 3)
    private BigDecimal quantiteConcernee;

    @Column(name = "date_reclamation", nullable = false)
    private LocalDate dateReclamation;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut", nullable = false, length = 30)
    @Builder.Default
    private StatutReclamation statut = StatutReclamation.OUVERTE;

    @Column(name = "reponse_fournisseur", columnDefinition = "TEXT")
    private String reponseFournisseur;

    @Column(name = "id_photos")
    private Long idPhotos;

    @Column(name = "id_reclamation_par", nullable = false)
    private Long idReclamationPar;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    /** Jeton HMAC pour lien de réponse sécurisé fournisseur */
    @Column(name = "reponse_token", length = 200)
    private String reponseToken;

    /** Expiration du jeton de réponse */
    @Column(name = "reponse_token_expire")
    private LocalDateTime reponseTokenExpire;

    /** Note qualité fournisseur au moment de la réclamation (pour historique) */
    @Column(name = "qualite_score_fournisseur", precision = 5, scale = 2)
    private BigDecimal qualiteScoreFournisseur;
}