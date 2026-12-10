package mg.itu.rh.achat.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.Setter;
import mg.itu.rh.commun.AuditableEntity;

import java.math.BigDecimal;

@Entity
@Table(name = "ligne_demande_achat")
@NoArgsConstructor
@Data
@EqualsAndHashCode(callSuper = false)
@Setter
public class LigneDemandeAchat extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_demande_achat", nullable = false)
    private DemandeAchat demandeAchat;

    @Column(nullable = false, length = 100)
    private String designation;

    @Column(length = 50)
    private String referenceArticle;

    @Column(nullable = false)
    private Integer quantite;

    @Column(name = "unite", length = 20)
    private String unite;

    @Column(name = "prix_unitaire_estime", precision = 14, scale = 2)
    private BigDecimal prixUnitaireEstime;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "est_dispatche_stock")
    private boolean estDispatcheStock = false;

    @Column(name = "quantite_dispatchee")
    private Integer quantiteDispatchee = 0;

    public LigneDemandeAchat(String designation, Integer quantite, String unite, 
                             BigDecimal prixUnitaireEstime, String description) {
        this.designation = designation;
        this.quantite = quantite;
        this.unite = unite;
        this.prixUnitaireEstime = prixUnitaireEstime;
        this.description = description;
    }
}
