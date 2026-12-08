package mg.itu.rh.assistant.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "message_ia")
@Getter
@Setter
@NoArgsConstructor
public class MessageIa {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_conversation", nullable = false)
    private ConversationIa conversation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String contenu;

    @Column(name = "nom_outil", length = 100)
    private String nomOutil;

    @Column(name = "date_heure", nullable = false)
    private LocalDateTime dateHeure;

    @Column(name = "duree_ms")
    private Long dureeMs;

    @Column(nullable = false, length = 20)
    private String statut;

    public enum Role {
        USER, ASSISTANT, TOOL
    }
}
