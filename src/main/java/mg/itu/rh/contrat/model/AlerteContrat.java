package mg.itu.rh.contrat.model;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;

@Entity
@Table(
    name = "alerte_contrat",
    uniqueConstraints = @UniqueConstraint(name = "uk_alerte_contrat_contrat_jours", columnNames = {"id_contrat", "jours_restants"})
)
@NoArgsConstructor
public class AlerteContrat extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_contrat", nullable = false)
    private Contrat contrat;

    @Column(name = "jours_restants", nullable = false)
    private int joursRestants;

    @Column(name = "date_alerte", nullable = false)
    private LocalDate dateAlerte;

    @Column(nullable = false, length = 255)
    private String message;

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Contrat getContrat() { return contrat; }
    public void setContrat(Contrat contrat) { this.contrat = contrat; }

    public int getJoursRestants() { return joursRestants; }
    public void setJoursRestants(int joursRestants) { this.joursRestants = joursRestants; }

    public LocalDate getDateAlerte() { return dateAlerte; }
    public void setDateAlerte(LocalDate dateAlerte) { this.dateAlerte = dateAlerte; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}
