package mg.itu.rh.assistant.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "briefing_manager")
@Getter
@Setter
@NoArgsConstructor
public class BriefingManager {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "id_manager", nullable = false)
    private Long managerId;

    @Column(nullable = false)
    private LocalDate semaine;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String contenu;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Source source;

    @Column(name = "date_creation", nullable = false)
    private LocalDateTime dateCreation;

    public enum Source {
        IA, MODELE
    }
}
