package mg.itu.rh.besoin.model;

import jakarta.persistence.*;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "demande_recrutement")
@NoArgsConstructor
public class DemandeRecrutement extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String reference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TypeDemande type;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_poste", nullable = false)
    private Poste poste;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_departement", nullable = false)
    private Departement departement;

    @Column(name = "effectif_demande", nullable = false)
    private int effectifDemande;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_motif", nullable = false)
    private MotifDemande motif;

    @Column(name = "commentaire_motif", columnDefinition = "TEXT")
    private String commentaireMotif;

    @Column(name = "budget_propose", nullable = false, precision = 14, scale = 2)
    private BigDecimal budgetPropose;

    @Column(name = "date_souhaitee", nullable = false)
    private LocalDate dateSouhaitee;

    /** Reference vers affectation, la cle etrangere sera ajoutee par le module 4. */
    @Column(name = "id_affectation_remplacee")
    private Long idAffectationRemplacee;

    /** Reference vers utilisateur, la cle etrangere sera ajoutee par le module 0. */
    @Column(name = "id_demandeur", nullable = false)
    private Long idDemandeur;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatutDemande statut;

    @Column(name = "date_creation", nullable = false)
    private LocalDateTime dateCreation;

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getReference() { return reference; }
    public void setReference(String reference) { this.reference = reference; }

    public TypeDemande getType() { return type; }
    public void setType(TypeDemande type) { this.type = type; }

    public Poste getPoste() { return poste; }
    public void setPoste(Poste poste) { this.poste = poste; }

    public Departement getDepartement() { return departement; }
    public void setDepartement(Departement departement) { this.departement = departement; }

    public int getEffectifDemande() { return effectifDemande; }
    public void setEffectifDemande(int effectifDemande) { this.effectifDemande = effectifDemande; }

    public MotifDemande getMotif() { return motif; }
    public void setMotif(MotifDemande motif) { this.motif = motif; }

    public String getCommentaireMotif() { return commentaireMotif; }
    public void setCommentaireMotif(String commentaireMotif) { this.commentaireMotif = commentaireMotif; }

    public BigDecimal getBudgetPropose() { return budgetPropose; }
    public void setBudgetPropose(BigDecimal budgetPropose) { this.budgetPropose = budgetPropose; }

    public LocalDate getDateSouhaitee() { return dateSouhaitee; }
    public void setDateSouhaitee(LocalDate dateSouhaitee) { this.dateSouhaitee = dateSouhaitee; }

    public Long getIdAffectationRemplacee() { return idAffectationRemplacee; }
    public void setIdAffectationRemplacee(Long idAffectationRemplacee) { this.idAffectationRemplacee = idAffectationRemplacee; }

    public Long getIdDemandeur() { return idDemandeur; }
    public void setIdDemandeur(Long idDemandeur) { this.idDemandeur = idDemandeur; }

    public StatutDemande getStatut() { return statut; }
    public void setStatut(StatutDemande statut) { this.statut = statut; }

    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime dateCreation) { this.dateCreation = dateCreation; }
}
