package mg.itu.rh.embauche.model;

import jakarta.persistence.*;
import lombok.NoArgsConstructor;
import mg.itu.rh.besoin.model.DemandeRecrutement;
import mg.itu.rh.besoin.model.Poste;
import mg.itu.rh.commun.AuditableEntity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "proposition_embauche")
@NoArgsConstructor
public class PropositionEmbauche extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30, updatable = false)
    private String reference;

    /**
     * References vers le module 2, les cles etrangeres seront ajoutees par ce
     * module.
     */
    @Column(name = "id_candidature", nullable = false, updatable = false)
    private Long idCandidature;

    @Column(name = "id_candidat", nullable = false, updatable = false)
    private Long idCandidat;

    @Column(name = "id_offre", updatable = false)
    private Long idOffre;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_demande", nullable = false, updatable = false)
    private DemandeRecrutement demande;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_poste", nullable = false)
    private Poste poste;

    /** Copie pour l'affichage et l'historique (le module 2 reste la source). */
    @Column(name = "nom_candidat", nullable = false, length = 200)
    private String nomCandidat;

    @Column(name = "salaire_propose", nullable = false, precision = 14, scale = 2)
    private BigDecimal salairePropose;

    @Column(nullable = false, length = 150)
    private String horaires;

    @Column(name = "lieu_travail", nullable = false, length = 150)
    private String lieuTravail;

    @Column(name = "date_debut_prevue", nullable = false)
    private LocalDate dateDebutPrevue;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_contrat", nullable = false, length = 10)
    private TypeContrat typeContrat = TypeContrat.CE;

    @Column(name = "date_limite_reponse", nullable = false)
    private LocalDate dateLimiteReponse;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutPropositionEnum statut;

    @Column(name = "date_envoi")
    private LocalDateTime dateEnvoi;

    @Column(name = "date_reponse")
    private LocalDateTime dateReponse;

    @Column(name = "motif_refus", columnDefinition = "TEXT")
    private String motifRefus;

    /**
     * Decision motivee de la RH pour passer outre un NON sur une condition
     * obligatoire (M3-RG06).
     */
    @Column(name = "motif_derogation", columnDefinition = "TEXT")
    private String motifDerogation;

    /**
     * Nombre de relances envoyees au candidat pour repondre aux conditions.
     * Permet de limiter les relances et de declencher la derogation apres plusieurs refus.
     */
    @Column(name = "nb_relances")
    private Integer nbRelances = 0;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_employe")
    private Employe employe;

    /**
     * Proposition refusee / expiree qui a conduit a celle-ci (liste d'attente, F6).
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_proposition_precedente")
    private PropositionEmbauche precedente;

    @OneToMany(mappedBy = "proposition", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<ReponseCondition> reponses = new ArrayList<>();

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getReference() { return reference; }
    public void setReference(String reference) { this.reference = reference; }

    public Long getIdCandidature() { return idCandidature; }
    public void setIdCandidature(Long idCandidature) { this.idCandidature = idCandidature; }

    public Long getIdCandidat() { return idCandidat; }
    public void setIdCandidat(Long idCandidat) { this.idCandidat = idCandidat; }

    public Long getIdOffre() { return idOffre; }
    public void setIdOffre(Long idOffre) { this.idOffre = idOffre; }

    public DemandeRecrutement getDemande() { return demande; }
    public void setDemande(DemandeRecrutement demande) { this.demande = demande; }

    public Poste getPoste() { return poste; }
    public void setPoste(Poste poste) { this.poste = poste; }

    public String getNomCandidat() { return nomCandidat; }
    public void setNomCandidat(String nomCandidat) { this.nomCandidat = nomCandidat; }

    public BigDecimal getSalairePropose() { return salairePropose; }
    public void setSalairePropose(BigDecimal salairePropose) { this.salairePropose = salairePropose; }

    public String getHoraires() { return horaires; }
    public void setHoraires(String horaires) { this.horaires = horaires; }

    public String getLieuTravail() { return lieuTravail; }
    public void setLieuTravail(String lieuTravail) { this.lieuTravail = lieuTravail; }

    public LocalDate getDateDebutPrevue() { return dateDebutPrevue; }
    public void setDateDebutPrevue(LocalDate dateDebutPrevue) { this.dateDebutPrevue = dateDebutPrevue; }

    public TypeContrat getTypeContrat() { return typeContrat; }
    public void setTypeContrat(TypeContrat typeContrat) { this.typeContrat = typeContrat; }

    public LocalDate getDateLimiteReponse() { return dateLimiteReponse; }
    public void setDateLimiteReponse(LocalDate dateLimiteReponse) { this.dateLimiteReponse = dateLimiteReponse; }

    public StatutPropositionEnum getStatut() { return statut; }
    public void setStatut(StatutPropositionEnum statut) { this.statut = statut; }

    public LocalDateTime getDateEnvoi() { return dateEnvoi; }
    public void setDateEnvoi(LocalDateTime dateEnvoi) { this.dateEnvoi = dateEnvoi; }

    public LocalDateTime getDateReponse() { return dateReponse; }
    public void setDateReponse(LocalDateTime dateReponse) { this.dateReponse = dateReponse; }

    public String getMotifRefus() { return motifRefus; }
    public void setMotifRefus(String motifRefus) { this.motifRefus = motifRefus; }

    public String getMotifDerogation() { return motifDerogation; }
    public void setMotifDerogation(String motifDerogation) { this.motifDerogation = motifDerogation; }

    public Integer getNbRelances() { return nbRelances; }
    public void setNbRelances(Integer nbRelances) { this.nbRelances = nbRelances; }

    public Employe getEmploye() { return employe; }
    public void setEmploye(Employe employe) { this.employe = employe; }

    public PropositionEmbauche getPrecedente() { return precedente; }
    public void setPrecedente(PropositionEmbauche precedente) { this.precedente = precedente; }

    public List<ReponseCondition> getReponses() { return reponses; }
    public void setReponses(List<ReponseCondition> reponses) { this.reponses = reponses; }
}