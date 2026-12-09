package mg.itu.rh.achat.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;

import java.time.LocalDate;

@Entity
@Table(name = "bon_retour")
@NoArgsConstructor
@Data
@EqualsAndHashCode(callSuper = false)
public class BonRetour extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String reference;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_bon_reception", nullable = false)
    private BonReception bonReception;

    @Column(nullable = false, length = 100)
    private String designation;

    @Column(nullable = false)
    private Integer quantite;

    @Column(name = "motif_retour", columnDefinition = "TEXT")
    private String motifRetour;

    @Column(name = "date_retour", nullable = false)
    private LocalDate dateRetour;

    @Column(name = "attestation_remise")
    private String attestationRemise;

    public BonRetour(String reference, BonReception bonReception, String designation, 
                    Integer quantite, String motifRetour) {
        this.reference = reference;
        this.bonReception = bonReception;
        this.designation = designation;
        this.quantite = quantite;
        this.motifRetour = motifRetour;
        this.dateRetour = LocalDate.now();
    }
}
