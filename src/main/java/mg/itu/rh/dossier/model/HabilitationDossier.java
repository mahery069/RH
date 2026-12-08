package mg.itu.rh.dossier.model;

import jakarta.persistence.*;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;

@Entity
@Table(name = "habilitation_dossier")
@NoArgsConstructor
public class HabilitationDossier extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String role;

    @Column(nullable = false, length = 50)
    private String rubrique;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NiveauAcces niveau;

    public enum NiveauAcces {
        AUCUN, LECTURE, ECRITURE
    }

    public enum Rubrique {
        IDENTITE, COORDONNEES, CONTRAT_SALAIRE, DOCUMENTS, DOCUMENTS_CONFIDENTIELS, CONGES, TEMPS
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getRubrique() { return rubrique; }
    public void setRubrique(String rubrique) { this.rubrique = rubrique; }

    public NiveauAcces getNiveau() { return niveau; }
    public void setNiveau(NiveauAcces niveau) { this.niveau = niveau; }
}
