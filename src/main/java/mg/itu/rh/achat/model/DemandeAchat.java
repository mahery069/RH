package mg.itu.rh.achat.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.Setter;
import mg.itu.rh.commun.AuditableEntity;
import mg.itu.rh.contrat.model.Employe;
import mg.itu.rh.besoin.model.Departement;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "demande_achat")
@NoArgsConstructor
@Data
@EqualsAndHashCode(callSuper = false)
public class DemandeAchat extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String reference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutDemandeAchat statut;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_demandeur", nullable = false)
    private Employe demandeur;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_departement", nullable = false)
    private Departement departement;

    @Column(name = "date_besoin", nullable = false)
    private LocalDate dateBesoin;

    @Column(name = "motif", columnDefinition = "TEXT")
    private String motif;

    @Column(name = "montant_total", precision = 14, scale = 2)
    private BigDecimal montantTotal;

    @Column(name = "est_matiere_premiere", nullable = false)
    private boolean estMatierePremiere;

    @Column(name = "date_soumission")
    private LocalDate dateSoumission;

    @Column(name = "date_validation_finale")
    private LocalDate dateValidationFinale;

    @OneToMany(mappedBy = "demandeAchat", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<LigneDemandeAchat> lignes = new ArrayList<>();

    @OneToMany(mappedBy = "demandeAchat", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ValidationDemandeAchat> validations = new ArrayList<>();

    public DemandeAchat(String reference, StatutDemandeAchat statut, Employe demandeur, 
                       Departement departement, LocalDate dateBesoin, String motif, 
                       boolean estMatierePremiere) {
        this.reference = reference;
        this.statut = statut;
        this.demandeur = demandeur;
        this.departement = departement;
        this.dateBesoin = dateBesoin;
        this.motif = motif;
        this.estMatierePremiere = estMatierePremiere;
    }

    public void addLigne(LigneDemandeAchat ligne) {
        lignes.add(ligne);
        ligne.setDemandeAchat(this);
        recalculerMontantTotal();
    }

    public void removeLigne(LigneDemandeAchat ligne) {
        lignes.remove(ligne);
        ligne.setDemandeAchat(null);
        recalculerMontantTotal();
    }

    private void recalculerMontantTotal() {
        montantTotal = lignes.stream()
            .map(l -> l.getPrixUnitaireEstime().multiply(BigDecimal.valueOf(l.getQuantite())))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
