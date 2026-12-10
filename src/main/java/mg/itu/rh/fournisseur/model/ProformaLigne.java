package mg.itu.rh.fournisseur.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import mg.itu.rh.commun.AuditableEntity;

import java.math.BigDecimal;

@Entity
@Table(name = "proforma_ligne")
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class ProformaLigne extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "proforma_id", nullable = false)
    @ToString.Exclude @EqualsAndHashCode.Exclude
    private Proforma proforma;

    @Column(name = "id_da_ligne")
    private Long idDaLigne;

    @Column(name = "id_article")
    private Long idArticle;

    @Column(precision = 14, scale = 3)
    private BigDecimal quantite;

    @Column(name = "prix_unitaire", precision = 14, scale = 2)
    private BigDecimal prixUnitaire;

    @Column(name = "taux_tva", precision = 5, scale = 2)
    private BigDecimal tauxTva;

    @Column(name = "qualite_note", precision = 3, scale = 1)
    private BigDecimal qualiteNote;
}
