package mg.itu.rh.contrat.model;

import jakarta.persistence.*;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;
import mg.itu.rh.socle.model.Document;
import mg.itu.rh.socle.model.Utilisateur;

import java.time.LocalDate;

@Entity
@Table(name = "document_employe")
@NoArgsConstructor
public class DocumentEmploye extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_employe", nullable = false)
    private Employe employe;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_type_document", nullable = false)
    private TypeDocumentAdmin typeDocument;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_document")
    private Document document;

    @Column(name = "date_emission")
    private LocalDate dateEmission;

    @Column(name = "date_expiration")
    private LocalDate dateExpiration;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutDocumentEmploye statut;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_verificateur")
    private Utilisateur verificateur;

    @Column(columnDefinition = "TEXT")
    private String commentaire;

    public enum StatutDocumentEmploye {
        EN_ATTENTE_VERIF, VALIDE, REFUSE, EXPIRE, ARCHIVE
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Employe getEmploye() { return employe; }
    public void setEmploye(Employe employe) { this.employe = employe; }

    public TypeDocumentAdmin getTypeDocument() { return typeDocument; }
    public void setTypeDocument(TypeDocumentAdmin typeDocument) { this.typeDocument = typeDocument; }

    public Document getDocument() { return document; }
    public void setDocument(Document document) { this.document = document; }

    public LocalDate getDateEmission() { return dateEmission; }
    public void setDateEmission(LocalDate dateEmission) { this.dateEmission = dateEmission; }

    public LocalDate getDateExpiration() { return dateExpiration; }
    public void setDateExpiration(LocalDate dateExpiration) { this.dateExpiration = dateExpiration; }

    public StatutDocumentEmploye getStatut() { return statut; }
    public void setStatut(StatutDocumentEmploye statut) { this.statut = statut; }

    public Utilisateur getVerificateur() { return verificateur; }
    public void setVerificateur(Utilisateur verificateur) { this.verificateur = verificateur; }

    public String getCommentaire() { return commentaire; }
    public void setCommentaire(String commentaire) { this.commentaire = commentaire; }
}
