package mg.itu.rh.achat.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "bon_reception")
@NoArgsConstructor
@Data
@EqualsAndHashCode(callSuper = false)
public class BonReception extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String reference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutReception statut;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_bon_commande", nullable = false)
    private BonCommande bonCommande;

    @Column(name = "date_reception", nullable = false)
    private LocalDate dateReception;

    @Column(name = "heure_reception")
    private LocalDateTime heureReception;

    @Column(name = "recepteur", length = 100)
    private String recepteur;

    @Column(name = "transporteur", length = 100)
    private String transporteur;

    @Column(name = "numero_lot", length = 50)
    private String numeroLot;

    @Column(name = "observation", columnDefinition = "TEXT")
    private String observation;

    @OneToMany(mappedBy = "bonReception", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<LigneBonReception> lignes = new ArrayList<>();

    @OneToMany(mappedBy = "bonReception", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<BonRetour> retours = new ArrayList<>();

    public BonReception(String reference, StatutReception statut, BonCommande bonCommande, 
                       LocalDate dateReception) {
        this.reference = reference;
        this.statut = statut;
        this.bonCommande = bonCommande;
        this.dateReception = dateReception;
        this.heureReception = LocalDateTime.now();
    }
}
