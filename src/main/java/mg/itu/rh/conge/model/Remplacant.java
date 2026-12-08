package mg.itu.rh.conge.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import mg.itu.rh.commun.AuditableEntity;

import java.time.LocalDate;

@Entity
@Table(name = "remplacant")
@Getter
@Setter
@NoArgsConstructor
public class Remplacant extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_employe_remplace", nullable = false)
    private mg.itu.rh.contrat.model.Employe employeRemplace;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_employe_remplacant", nullable = false)
    private mg.itu.rh.contrat.model.Employe employeRemplacant;

    @Column(name = "date_debut", nullable = false)
    private LocalDate dateDebut;

    @Column(name = "date_fin", nullable = false)
    private LocalDate dateFin;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_demande_conge")
    private DemandeConge demandeConge;

    @Column(name = "accepte", nullable = false)
    private Boolean accepte = false;

    @Column(columnDefinition = "TEXT")
    private String commentaire;
}
