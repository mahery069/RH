package mg.itu.rh.assistant.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "conversation_ia")
@Getter
@Setter
@NoArgsConstructor
public class ConversationIa {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_utilisateur", nullable = false)
    private mg.itu.rh.socle.model.Utilisateur utilisateur;

    @Column(nullable = false, length = 200)
    private String titre;

    @Column(name = "date_creation", nullable = false)
    private LocalDateTime dateCreation;
}
