package mg.itu.rh.besoin.model;

import jakarta.persistence.*;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** Une ligne par etape de validation : permet de savoir qui a valide quoi et quand. */
@Entity
@Table(name = "validation")
@NoArgsConstructor
public class Validation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_demande", nullable = false)
    private DemandeRecrutement demande;

    @Column(name = "ordre_etape", nullable = false)
    private int ordreEtape;

    @Enumerated(EnumType.STRING)
    @Column(name = "role_requis", nullable = false, length = 20)
    private RoleValidation roleRequis;

    @Column(name = "id_validateur")
    private Long idValidateur;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DecisionValidation decision;

    @Column(nullable = false)
    private boolean automatique;

    @Column(columnDefinition = "TEXT")
    private String commentaire;

    @Column(name = "date_decision")
    private LocalDateTime dateDecision;

    @Column(name = "date_creation", nullable = false)
    private LocalDateTime dateCreation;

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public DemandeRecrutement getDemande() { return demande; }
    public void setDemande(DemandeRecrutement demande) { this.demande = demande; }

    public int getOrdreEtape() { return ordreEtape; }
    public void setOrdreEtape(int ordreEtape) { this.ordreEtape = ordreEtape; }

    public RoleValidation getRoleRequis() { return roleRequis; }
    public void setRoleRequis(RoleValidation roleRequis) { this.roleRequis = roleRequis; }

    public Long getIdValidateur() { return idValidateur; }
    public void setIdValidateur(Long idValidateur) { this.idValidateur = idValidateur; }

    public DecisionValidation getDecision() { return decision; }
    public void setDecision(DecisionValidation decision) { this.decision = decision; }

    public boolean isAutomatique() { return automatique; }
    public void setAutomatique(boolean automatique) { this.automatique = automatique; }

    public String getCommentaire() { return commentaire; }
    public void setCommentaire(String commentaire) { this.commentaire = commentaire; }

    public LocalDateTime getDateDecision() { return dateDecision; }
    public void setDateDecision(LocalDateTime dateDecision) { this.dateDecision = dateDecision; }

    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime dateCreation) { this.dateCreation = dateCreation; }
}
