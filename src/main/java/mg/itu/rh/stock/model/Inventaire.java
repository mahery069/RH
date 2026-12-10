package mg.itu.rh.stock.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "inventaire")
@NoArgsConstructor
@Data
@EqualsAndHashCode(callSuper = false)
public class Inventaire extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String reference;

    @Column(name = "date_inventaire", nullable = false)
    private LocalDate dateInventaire;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutInventaire statut;

    @Column(name = "date_debut")
    private LocalDate dateDebut;

    @Column(name = "date_fin")
    private LocalDate dateFin;

    @Column(name = "date_validation")
    private LocalDate dateValidation;

    @Column(name = "commentaire", columnDefinition = "TEXT")
    private String commentaire;

    @OneToMany(mappedBy = "inventaire", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<LigneInventaire> lignes = new ArrayList<>();

    public Inventaire(String reference, LocalDate dateInventaire, StatutInventaire statut) {
        this.reference = reference;
        this.dateInventaire = dateInventaire;
        this.statut = statut;
    }

    public enum StatutInventaire {
        BROUILLON,
        EN_COURS,
        TERMINE,
        VALIDE,
        ANNULE
    }
}
