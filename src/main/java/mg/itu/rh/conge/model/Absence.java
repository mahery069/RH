package mg.itu.rh.conge.model;

import jakarta.persistence.*;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "absence")
@NoArgsConstructor
public class Absence extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_employe", nullable = false)
    private mg.itu.rh.contrat.model.Employe employe;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private Nature nature;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_type_conge")
    private TypeConge typeConge;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_demande_conge")
    private DemandeConge demandeConge;

    @Column(name = "date_debut", nullable = false)
    private LocalDate dateDebut;

    @Column(name = "date_fin", nullable = false)
    private LocalDate dateFin;

    @Column(name = "nb_jours", nullable = false, precision = 5, scale = 2)
    private BigDecimal nbJours;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut_justificatif", nullable = false, length = 20)
    private StatutJustificatif statutJustificatif;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_document")
    private mg.itu.rh.socle.model.Document document;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "declare_par")
    private mg.itu.rh.socle.model.Utilisateur declarePar;

    @Column(name = "date_declaration", nullable = false)
    private LocalDate dateDeclaration;

    public enum Nature {
        CONGE, MALADIE, ABSENCE_INJUSTIFIEE, AUTORISATION, AUTRE
    }

    public enum StatutJustificatif {
        NON_REQUIS, A_FOURNIR, FOURNI, VALIDE, REFUSE
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public mg.itu.rh.contrat.model.Employe getEmploye() { return employe; }
    public void setEmploye(mg.itu.rh.contrat.model.Employe employe) { this.employe = employe; }

    public Nature getNature() { return nature; }
    public void setNature(Nature nature) { this.nature = nature; }

    public TypeConge getTypeConge() { return typeConge; }
    public void setTypeConge(TypeConge typeConge) { this.typeConge = typeConge; }

    public DemandeConge getDemandeConge() { return demandeConge; }
    public void setDemandeConge(DemandeConge demandeConge) { this.demandeConge = demandeConge; }

    public LocalDate getDateDebut() { return dateDebut; }
    public void setDateDebut(LocalDate dateDebut) { this.dateDebut = dateDebut; }

    public LocalDate getDateFin() { return dateFin; }
    public void setDateFin(LocalDate dateFin) { this.dateFin = dateFin; }

    public BigDecimal getNbJours() { return nbJours; }
    public void setNbJours(BigDecimal nbJours) { this.nbJours = nbJours; }

    public StatutJustificatif getStatutJustificatif() { return statutJustificatif; }
    public void setStatutJustificatif(StatutJustificatif statutJustificatif) { this.statutJustificatif = statutJustificatif; }

    public mg.itu.rh.socle.model.Document getDocument() { return document; }
    public void setDocument(mg.itu.rh.socle.model.Document document) { this.document = document; }

    public mg.itu.rh.socle.model.Utilisateur getDeclarePar() { return declarePar; }
    public void setDeclarePar(mg.itu.rh.socle.model.Utilisateur declarePar) { this.declarePar = declarePar; }

    public LocalDate getDateDeclaration() { return dateDeclaration; }
    public void setDateDeclaration(LocalDate dateDeclaration) { this.dateDeclaration = dateDeclaration; }
}
