package mg.itu.rh.achat.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "demande_achat_v2")
@NoArgsConstructor
@Data
@EqualsAndHashCode(callSuper = false)
public class DemandeAchatV2 extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String reference;

    @Column(name = "id_demandeur")
    private Long idDemandeur;

    @Column(name = "id_departement")
    private Long idDepartement;

    @Column(name = "id_centre_cout")
    private Long idCentreCout;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Nature nature;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Urgence urgence = Urgence.NORMALE;

    @Column(columnDefinition = "TEXT")
    private String justification;

    @Column(name = "date_souhaitee")
    @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE)
    private LocalDate dateSouhaitee;

    @Column(precision = 14, scale = 2)
    private BigDecimal montantEstime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Statut statut = Statut.BROUILLON;

    @OneToMany(mappedBy = "demandeAchat", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    @lombok.ToString.Exclude
    private List<LigneDemandeAchatV2> lignes = new ArrayList<>();

    public enum Nature {
        MATIERE_PREMIERE,
        NON_MATIERE_PREMIERE
    }

    public enum Urgence {
        NORMALE,
        URGENTE
    }

    public enum Statut {
        BROUILLON,
        SOUMISE,
        APPROUVEE,
        REJETEE,
        SERVIE_PAR_STOCK,
        EN_CONSULTATION,
        COMMANDEE,
        CLOTUREE,
        ANNULEE
    }

    public void addLigne(LigneDemandeAchatV2 ligne) {
        lignes.add(ligne);
        ligne.setDemandeAchat(this);
    }
}
