package mg.itu.rh.temps.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import mg.itu.rh.commun.AuditableEntity;

import java.time.LocalDate;

@Entity
@Table(name = "jour_ferie")
@Getter
@Setter
@NoArgsConstructor
public class JourFerie extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private LocalDate date;

    @Column(nullable = false, length = 100)
    private String libelle;
}
