package mg.itu.rh.socle.model;

import jakarta.persistence.*;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

import java.time.LocalDateTime;

/** Une ligne du journal ne se modifie jamais (Hibernate + trigger PostgreSQL). */
@Entity
@Immutable
@Table(name = "journal_mouvement")
@NoArgsConstructor
public class JournalMouvement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String entite;

    @Column(name = "id_entite")
    private Long idEntite;

    @Column(nullable = false, length = 60)
    private String action;

    @Column(name = "ancien_etat", columnDefinition = "TEXT")
    private String ancienEtat;

    @Column(name = "nouvel_etat", columnDefinition = "TEXT")
    private String nouvelEtat;

    @Column(name = "id_utilisateur")
    private Long idUtilisateur;

    @Column(name = "date_heure", nullable = false)
    private LocalDateTime dateHeure;

    @Column(columnDefinition = "TEXT")
    private String commentaire;

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getEntite() { return entite; }
    public void setEntite(String entite) { this.entite = entite; }

    public Long getIdEntite() { return idEntite; }
    public void setIdEntite(Long idEntite) { this.idEntite = idEntite; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public String getAncienEtat() { return ancienEtat; }
    public void setAncienEtat(String ancienEtat) { this.ancienEtat = ancienEtat; }

    public String getNouvelEtat() { return nouvelEtat; }
    public void setNouvelEtat(String nouvelEtat) { this.nouvelEtat = nouvelEtat; }

    public Long getIdUtilisateur() { return idUtilisateur; }
    public void setIdUtilisateur(Long idUtilisateur) { this.idUtilisateur = idUtilisateur; }

    public LocalDateTime getDateHeure() { return dateHeure; }
    public void setDateHeure(LocalDateTime dateHeure) { this.dateHeure = dateHeure; }

    public String getCommentaire() { return commentaire; }
    public void setCommentaire(String commentaire) { this.commentaire = commentaire; }
}