package mg.itu.rh.stock.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;
import mg.itu.rh.socle.model.Utilisateur;

import java.time.LocalDateTime;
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

    @Column(nullable = false, unique = true, length = 50)
    private String numero;

    @Column(name = "date_inventaire", nullable = false)
    private LocalDateTime dateInventaire;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_depot", nullable = false)
    private Depot depot;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TypeInventaire type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutInventaire statut;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_ouvert_par", nullable = false)
    private Utilisateur ouvertPar;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_approbateur")
    private Utilisateur approbateur;

    @Column(name = "date_approbation")
    private LocalDateTime dateApprobation;

    @OneToMany(mappedBy = "inventaire", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<LigneInventaire> lignes = new ArrayList<>();

    public enum TypeInventaire {
        TOTAL,
        TOURNANT
    }

    public enum StatutInventaire {
        OUVERT,
        COMPTE,
        RAPPROCHE,
        APPROUVE,
        CLOTURE
    }
}
