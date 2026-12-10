package mg.itu.rh.fournisseur.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import mg.itu.rh.commun.AuditableEntity;

import java.math.BigDecimal;

@Entity
@Table(name = "proposition_choix")
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class PropositionChoix extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "consultation_id", nullable = false)
    @ToString.Exclude @EqualsAndHashCode.Exclude
    private Consultation consultation;

    @Column(name = "id_proforma_propose")
    private Long idProformaPropose;

    @Column(name = "id_proforma_choisi")
    private Long idProformaChoisi;

    @Column(name = "mode_decision", length = 20)
    private String modeDecision;

    private Double score;

    @Column(length = 1000)
    private String explication;

    @Column(length = 2000)
    private String avantages;

    @Column(length = 2000)
    private String inconvenients;

    @Column(name = "ecart_prix_pct", precision = 8, scale = 2)
    private BigDecimal ecartPrixPct;

    @Column(name = "ecart_delai_livraison_j")
    private Integer ecartDelaiLivraisonJ;

    @Column(name = "ecart_delai_paiement_j")
    private Integer ecartDelaiPaiementJ;

    @Column(name = "id_propose_par")
    private Long idProposePar;

    @Column(name = "budget_suffisant")
    private Boolean budgetSuffisant;

    @Column(name = "avis_finance_favorable")
    private Boolean avisFinanceFavorable;

    @Column(name = "avis_finance", length = 2000)
    private String avisFinance;

    @Column(name = "id_avis_finance_par")
    private Long idAvisFinancePar;

    @Enumerated(EnumType.STRING)
    @Column(name = "decision_dg", length = 20)
    private DecisionDg decisionDg;

    @Column(name = "motif_dg", length = 2000)
    private String motifDg;

    @Column(name = "urgence_dg", nullable = false)
    private boolean urgenceDg;

    @Column(name = "id_decide_par")
    private Long idDecidePar;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutProposition statut = StatutProposition.PROPOSEE;
}
