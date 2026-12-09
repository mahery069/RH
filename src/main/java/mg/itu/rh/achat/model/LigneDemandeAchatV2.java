package mg.itu.rh.achat.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;

import java.math.BigDecimal;

@Entity
@Table(name = "demande_achat_ligne")
@NoArgsConstructor
@Data
@EqualsAndHashCode(callSuper = false)
public class LigneDemandeAchatV2 extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "id_da", insertable = false, updatable = false)
    private Long idDa;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_da")
    @lombok.ToString.Exclude
    private DemandeAchatV2 demandeAchat;

    @Column(name = "id_article")
    private Long idArticle;

    @Column(name = "description_libre", length = 200)
    private String descriptionLibre;

    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal quantite;

    @Column(precision = 14, scale = 2)
    private BigDecimal prixEstime;

    @Column(name = "qte_dispatchee", precision = 14, scale = 3)
    private BigDecimal qteDispatchee = BigDecimal.ZERO;

    @Column(name = "qte_a_acheter", precision = 14, scale = 3)
    private BigDecimal qteAcheter;

    @Column(name = "statut_ligne", length = 30)
    private String statutLigne = "EN_ATTENTE";
}
