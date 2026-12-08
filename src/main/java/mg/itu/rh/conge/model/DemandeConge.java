package mg.itu.rh.conge.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import mg.itu.rh.commun.AuditableEntity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "demande_conge")
@Getter
@Setter
@NoArgsConstructor
public class DemandeConge extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_employe", nullable = false)
    private mg.itu.rh.contrat.model.Employe employe;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_type_conge", nullable = false)
    private TypeConge typeConge;

    @Column(name = "date_debut", nullable = false)
    private LocalDate dateDebut;

    @Column(name = "demi_debut", nullable = false)
    private Boolean demiDebut;

    @Column(name = "date_fin", nullable = false)
    private LocalDate dateFin;

    @Column(name = "demi_fin", nullable = false)
    private Boolean demiFin;

    @Column(name = "nb_jours", nullable = false, precision = 5, scale = 2)
    private BigDecimal nbJours;

    @Column(columnDefinition = "TEXT")
    private String motif;

    @Column(name = "motifs_auto", columnDefinition = "TEXT")
    private String motifsAuto;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Statut statut;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_justificatif_document")
    private mg.itu.rh.socle.model.Document justificatifDocument;

    @Column(name = "date_creation", nullable = false)
    private LocalDate dateCreation;

    @Column(name = "date_rappel_manager")
    private LocalDateTime dateRappelManager;

    @Column(name = "date_rappel_rh")
    private LocalDateTime dateRappelRh;

    @Column(name = "date_escalade_rh")
    private LocalDateTime dateEscaladeRh;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_remplacant")
    private mg.itu.rh.contrat.model.Employe remplacant;

    public enum Statut {
        BROUILLON, SOUMISE, VALIDEE_MANAGER, APPROUVEE, REFUSEE, ANNULEE, REVOQUEE
    }
}
