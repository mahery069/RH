package mg.itu.rh.conge.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "mouvement_solde")
@Getter
@Setter
@NoArgsConstructor
public class MouvementSolde {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_solde", nullable = false)
    private SoldeConge solde;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_mouvement", nullable = false, length = 20)
    private TypeMouvement typeMouvement;

    @Column(name = "nombre_jours", nullable = false, precision = 5, scale = 2)
    private BigDecimal nombreJours;

    @Column(name = "solde_avant", nullable = false, precision = 5, scale = 2)
    private BigDecimal soldeAvant;

    @Column(name = "solde_apres", nullable = false, precision = 5, scale = 2)
    private BigDecimal soldeApres;

    @Column(name = "date_mouvement", nullable = false)
    private LocalDate dateMouvement;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_demande_conge")
    private DemandeConge demandeConge;

    @Column(columnDefinition = "TEXT")
    private String commentaire;

    @Column(nullable = false)
    private java.time.Instant createdAt;

    public enum TypeMouvement {
        ACQUISITION, PRISE, REPORT, EXPIRATION, ANNULATION
    }
}
