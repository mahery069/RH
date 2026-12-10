package mg.itu.rh.finance.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "exception_rapprochement")
@NoArgsConstructor
@Data
public class ExceptionRapprochement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "id_facture", nullable = false)
    private Long idFacture;

    @Column(name = "id_ligne_facture")
    private Long idLigneFacture;

    @Column(name = "type_exception", length = 50)
    private String typeException;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String motif;

    @Column(name = "id_autorise_par", nullable = false)
    private Long idAutorisePar;

    @Column(name = "date_autorisation", nullable = false)
    private LocalDateTime dateAutorisation = LocalDateTime.now();
}
