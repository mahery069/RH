package mg.itu.rh.fournisseur.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;

import java.time.LocalDate;

@Entity
@Table(name = "consultation")
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class Consultation extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String reference;

    @Column(name = "id_da", nullable = false)
    private Long idDa;

    @Column(name = "date_lancement")
    private LocalDate dateLancement;

    @Column(name = "date_limite_reponse")
    private LocalDate dateLimiteReponse;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutConsultation statut = StatutConsultation.OUVERTE;

    @Column(name = "motif_exception_fournisseur_unique", columnDefinition = "TEXT")
    private String motifExceptionFournisseurUnique;
}
