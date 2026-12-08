package mg.itu.rh.contrat.model;

import jakarta.persistence.*;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity(name = "contratCandidat")
@Table(name = "candidat")
@NoArgsConstructor
public class Candidat extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String reference;

    @Column(nullable = false, length = 100)
    private String nom;

    @Column(nullable = false, length = 100)
    private String prenom;

    @Column(length = 150)
    private String email;

    @Column(length = 20)
    private String telephone;

    @Column(columnDefinition = "TEXT")
    private String cv;

    @Column(columnDefinition = "TEXT")
    private String lettreMotivation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_poste")
    private mg.itu.rh.besoin.model.Poste poste;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutCandidat statut;

    @Column(columnDefinition = "TEXT")
    private String questionnaireReponse;

    @Column(name = "date_questionnaire")
    private LocalDate dateQuestionnaire;

    @Column(name = "date_validation_rh")
    private LocalDate dateValidationRh;

    @Column(name = "date_creation", nullable = false)
    private LocalDateTime dateCreation;

    @Column(name = "id_employe_cree")
    private Long idEmployeCree;

    @Column(name = "id_contrat_cree")
    private Long idContratCree;

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getReference() { return reference; }
    public void setReference(String reference) { this.reference = reference; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public String getPrenom() { return prenom; }
    public void setPrenom(String prenom) { this.prenom = prenom; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getTelephone() { return telephone; }
    public void setTelephone(String telephone) { this.telephone = telephone; }

    public String getCv() { return cv; }
    public void setCv(String cv) { this.cv = cv; }

    public String getLettreMotivation() { return lettreMotivation; }
    public void setLettreMotivation(String lettreMotivation) { this.lettreMotivation = lettreMotivation; }

    public mg.itu.rh.besoin.model.Poste getPoste() { return poste; }
    public void setPoste(mg.itu.rh.besoin.model.Poste poste) { this.poste = poste; }

    public StatutCandidat getStatut() { return statut; }
    public void setStatut(StatutCandidat statut) { this.statut = statut; }

    public String getQuestionnaireReponse() { return questionnaireReponse; }
    public void setQuestionnaireReponse(String questionnaireReponse) { this.questionnaireReponse = questionnaireReponse; }

    public LocalDate getDateQuestionnaire() { return dateQuestionnaire; }
    public void setDateQuestionnaire(LocalDate dateQuestionnaire) { this.dateQuestionnaire = dateQuestionnaire; }

    public LocalDate getDateValidationRh() { return dateValidationRh; }
    public void setDateValidationRh(LocalDate dateValidationRh) { this.dateValidationRh = dateValidationRh; }

    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime dateCreation) { this.dateCreation = dateCreation; }

    public Long getIdEmployeCree() { return idEmployeCree; }
    public void setIdEmployeCree(Long idEmployeCree) { this.idEmployeCree = idEmployeCree; }

    public Long getIdContratCree() { return idContratCree; }
    public void setIdContratCree(Long idContratCree) { this.idContratCree = idContratCree; }
}
