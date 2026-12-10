package mg.itu.rh.dossier.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "fournisseur")
@NoArgsConstructor
@Data
@EqualsAndHashCode(callSuper = false)
public class Fournisseur extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String code;

    @Column(nullable = false, length = 200)
    private String raisonSociale;

    @Column(length = 200)
    private String adresse;

    @Column(length = 50)
    private String telephone;

    @Column(length = 100)
    private String email;

    @Column(name = "numero_tva", length = 50)
    private String numeroTva;

    @Column(name = "numero_registre_commerce", length = 50)
    private String numeroRegistreCommerce;

    @Column(length = 30)
    private String nif;

    @Column(length = 30)
    private String stat;

    @Column(name = "delai_paiement_defaut_j")
    private Integer delaiPaiementDefautJ;

    @Column(name = "delai_livraison_moyen_jours")
    private Integer delaiLivraisonMoyenJours;

    @Column(name = "est_actif", nullable = false)
    private boolean estActif = true;

    @Column(name = "note_qualite")
    private Integer noteQualite;

    @Column(name = "commentaire", columnDefinition = "TEXT")
    private String commentaire;

    @OneToMany(mappedBy = "fournisseur")
    private List<mg.itu.rh.achat.model.BonCommande> bonsCommande = new ArrayList<>();

    @OneToMany(mappedBy = "fournisseur")
    private List<mg.itu.rh.finance.model.Facture> factures = new ArrayList<>();

    public Fournisseur(String code, String raisonSociale) {
        this.code = code;
        this.raisonSociale = raisonSociale;
    }
}
