package mg.itu.rh.achat.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;

@Entity
@Table(name = "ligne_bon_reception")
@NoArgsConstructor
@Data
@EqualsAndHashCode(callSuper = false)
public class LigneBonReception extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_bon_reception", nullable = false)
    private BonReception bonReception;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_ligne_bon_commande")
    private LigneBonCommande ligneBonCommande;

    @Column(nullable = false, length = 100)
    private String designation;

    @Column(nullable = false)
    private Integer quantiteCommandee;

    @Column(nullable = false)
    private Integer quantiteRecue;

    @Column(name = "quantite_conforme")
    private Integer quantiteConforme;

    @Column(name = "quantite_defectueuse")
    private Integer quantiteDefectueuse = 0;

    @Column(name = "est_conforme")
    private boolean estConforme = true;

    @Column(name = "observation", columnDefinition = "TEXT")
    private String observation;

    public LigneBonReception(String designation, Integer quantiteCommandee, Integer quantiteRecue) {
        this.designation = designation;
        this.quantiteCommandee = quantiteCommandee;
        this.quantiteRecue = quantiteRecue;
        this.quantiteConforme = quantiteRecue;
    }
}
