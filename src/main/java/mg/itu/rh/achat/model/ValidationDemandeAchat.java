package mg.itu.rh.achat.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;
import mg.itu.rh.contrat.model.Employe;

import java.time.LocalDateTime;

@Entity
@Table(name = "validation_demande_achat")
@NoArgsConstructor
@Data
@EqualsAndHashCode(callSuper = false)
public class ValidationDemandeAchat extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_demande_achat", nullable = false)
    private DemandeAchat demandeAchat;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_validateur", nullable = false)
    private Employe validateur;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EtapeValidation etape;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DecisionValidation decision;

    @Column(name = "date_decision", nullable = false)
    private LocalDateTime dateDecision;

    @Column(name = "commentaire", columnDefinition = "TEXT")
    private String commentaire;

    public ValidationDemandeAchat(DemandeAchat demandeAchat, Employe validateur, 
                                 EtapeValidation etape, DecisionValidation decision, 
                                 String commentaire) {
        this.demandeAchat = demandeAchat;
        this.validateur = validateur;
        this.etape = etape;
        this.decision = decision;
        this.dateDecision = LocalDateTime.now();
        this.commentaire = commentaire;
    }

    public enum EtapeValidation {
        CHEF_DEPARTEMENT,
        ACHAT,
        FINANCE,
        DIRECTION_GENERALE
    }

    public enum DecisionValidation {
        APPROUVEE,
        REJETEE
    }
}
