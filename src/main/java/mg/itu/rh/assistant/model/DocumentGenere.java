package mg.itu.rh.assistant.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "document_genere")
@Getter
@Setter
@NoArgsConstructor
public class DocumentGenere {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "id_employe")
    private Long employeId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private Type type;

    @Column(name = "contenu_html", nullable = false, columnDefinition = "TEXT")
    private String contenuHtml;

    @Column(name = "id_document")
    private Long documentId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Statut statut;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "genere_par", nullable = false)
    private mg.itu.rh.socle.model.Utilisateur generePar;

    @Column(name = "date_creation", nullable = false)
    private LocalDateTime dateCreation;

    public enum Type {
        ATTESTATION_TRAVAIL, LETTRE_BIENVENUE, COURRIER_REFUS, AUTRE
    }

    public enum Statut {
        BROUILLON, VALIDE
    }
}
