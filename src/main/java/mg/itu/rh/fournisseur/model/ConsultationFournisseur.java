package mg.itu.rh.fournisseur.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import mg.itu.rh.commun.AuditableEntity;
import mg.itu.rh.dossier.model.Fournisseur;

import java.time.LocalDate;

@Entity
@Table(name = "consultation_fournisseur",
       uniqueConstraints = @UniqueConstraint(columnNames = {"consultation_id", "fournisseur_id"}))
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class ConsultationFournisseur extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "consultation_id", nullable = false)
    @ToString.Exclude @EqualsAndHashCode.Exclude
    private Consultation consultation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fournisseur_id", nullable = false)
    @ToString.Exclude @EqualsAndHashCode.Exclude
    private Fournisseur fournisseur;

    @Column(name = "date_envoi")
    private LocalDate dateEnvoi;

    @Column(name = "a_repondu", nullable = false)
    private boolean aRepondu;
}
