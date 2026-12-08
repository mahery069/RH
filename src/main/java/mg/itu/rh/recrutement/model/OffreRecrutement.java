package mg.itu.rh.recrutement.model;

import jakarta.persistence.*;
import lombok.NoArgsConstructor;
import mg.itu.rh.besoin.model.DemandeRecrutement;
import mg.itu.rh.commun.AuditableEntity;

import java.time.LocalDate;

@Entity
@Table(name = "offre_recrutement")
@NoArgsConstructor
public class OffreRecrutement extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_demande", nullable = false, unique = true)
    private DemandeRecrutement demande;

    @Column(nullable = false, unique = true, length = 30)
    private String reference;

    @Column(nullable = false, length = 150)
    private String intitule;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(length = 200)
    private String lieu;

    @Column(name = "date_publication")
    private LocalDate datePublication;

    @Column(name = "date_cloture")
    private LocalDate dateCloture;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private StatutOffre statut;

    @Column(name = "motif_cloture", columnDefinition = "TEXT")
    private String motifCloture;

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public DemandeRecrutement getDemande() { return demande; }
    public void setDemande(DemandeRecrutement demande) { this.demande = demande; }

    public String getReference() { return reference; }
    public void setReference(String reference) { this.reference = reference; }

    public String getIntitule() { return intitule; }
    public void setIntitule(String intitule) { this.intitule = intitule; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getLieu() { return lieu; }
    public void setLieu(String lieu) { this.lieu = lieu; }

    public LocalDate getDatePublication() { return datePublication; }
    public void setDatePublication(LocalDate datePublication) { this.datePublication = datePublication; }

    public LocalDate getDateCloture() { return dateCloture; }
    public void setDateCloture(LocalDate dateCloture) { this.dateCloture = dateCloture; }

    public StatutOffre getStatut() { return statut; }
    public void setStatut(StatutOffre statut) { this.statut = statut; }

    public String getMotifCloture() { return motifCloture; }
    public void setMotifCloture(String motifCloture) { this.motifCloture = motifCloture; }

    public boolean isActive() {
        return statut == StatutOffre.BROUILLON || statut == StatutOffre.PUBLIEE;
    }

    public boolean isOuverteAuxCandidatures() {
        if (statut != StatutOffre.PUBLIEE) {
            return false;
        }
        if (datePublication == null) {
            return false;
        }
        if (datePublication.isAfter(LocalDate.now())) {
            return false;
        }
        return dateCloture == null || !dateCloture.isBefore(LocalDate.now());
    }
}
