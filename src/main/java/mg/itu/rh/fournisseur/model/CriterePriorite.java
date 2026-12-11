package mg.itu.rh.fournisseur.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import mg.itu.rh.commun.AuditableEntity;

/** Poids d'un critère de notation, défini par un acteur (demandeur, finance, achat, DG). */
@Entity
@Table(name = "critere_priorite")
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class CriterePriorite extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "consultation_id", nullable = false)
    @ToString.Exclude @EqualsAndHashCode.Exclude
    private Consultation consultation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TypeCritere critere;

    @Column(nullable = false)
    private double poids;

    @Enumerated(EnumType.STRING)
    @Column(name = "defini_par", nullable = false, length = 20)
    private DefiniPar definiPar;

    @Column(name = "id_utilisateur")
    private Long idUtilisateur;
}
