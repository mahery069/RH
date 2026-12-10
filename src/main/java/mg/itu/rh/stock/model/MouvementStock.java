package mg.itu.rh.stock.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;
import mg.itu.rh.contrat.model.Employe;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "mouvement_stock")
@NoArgsConstructor
@Data
@EqualsAndHashCode(callSuper = false)
public class MouvementStock extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String reference;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_article", nullable = false)
    private Article article;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TypeMouvementStock type;

    @Column(nullable = false)
    private Integer quantite;

    @Column(name = "stock_avant")
    private Integer stockAvant;

    @Column(name = "stock_apres")
    private Integer stockApres;

    @Column(name = "prix_unitaire", precision = 14, scale = 2)
    private BigDecimal prixUnitaire;

    @Column(name = "date_mouvement", nullable = false)
    private LocalDate dateMouvement;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_operateur")
    private Employe operateur;

    @Column(name = "document_source", length = 50)
    private String documentSource;

    @Column(name = "id_document_source")
    private Long idDocumentSource;

    @Column(name = "motif", columnDefinition = "TEXT")
    private String motif;

    public MouvementStock(String reference, Article article, TypeMouvementStock type, 
                          Integer quantite, String documentSource, Long idDocumentSource) {
        this.reference = reference;
        this.article = article;
        this.type = type;
        this.quantite = quantite;
        this.dateMouvement = LocalDate.now();
        this.documentSource = documentSource;
        this.idDocumentSource = idDocumentSource;
    }
}
