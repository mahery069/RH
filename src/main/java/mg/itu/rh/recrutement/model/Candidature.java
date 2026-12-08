package mg.itu.rh.recrutement.model;

import jakarta.persistence.*;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;

import java.time.LocalDateTime;

@Entity
@Table(name = "candidature",
        uniqueConstraints = @UniqueConstraint(columnNames = {"id_offre", "id_candidat"}))
@NoArgsConstructor
public class Candidature extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_offre", nullable = false)
    private OffreRecrutement offre;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_candidat", nullable = false)
    private Candidat candidat;

    @Column(name = "date_candidature", nullable = false)
    private LocalDateTime dateCandidature;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatutCandidature statut;

    @Column(columnDefinition = "TEXT")
    private String motif;

    @Column(name = "id_cv_document")
    private Long idCvDocument;

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public OffreRecrutement getOffre() { return offre; }
    public void setOffre(OffreRecrutement offre) { this.offre = offre; }

    public Candidat getCandidat() { return candidat; }
    public void setCandidat(Candidat candidat) { this.candidat = candidat; }

    public LocalDateTime getDateCandidature() { return dateCandidature; }
    public void setDateCandidature(LocalDateTime dateCandidature) { this.dateCandidature = dateCandidature; }

    public StatutCandidature getStatut() { return statut; }
    public void setStatut(StatutCandidature statut) { this.statut = statut; }

    public String getMotif() { return motif; }
    public void setMotif(String motif) { this.motif = motif; }

    public Long getIdCvDocument() { return idCvDocument; }
    public void setIdCvDocument(Long idCvDocument) { this.idCvDocument = idCvDocument; }
}
