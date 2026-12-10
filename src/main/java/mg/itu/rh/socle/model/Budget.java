package mg.itu.rh.socle.model;

import jakarta.persistence.*;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;

import java.math.BigDecimal;
import java.time.Year;

@Entity
@Table(name = "budget")
@NoArgsConstructor
public class Budget extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_centre_cout", nullable = false)
    private CentreCout centreCout;

    @Column(nullable = false)
    private Year annee;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal montantAlloue;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal montantEngage = BigDecimal.ZERO;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal montantConsomme = BigDecimal.ZERO;

    @Column(nullable = false)
    private boolean actif = true;

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public CentreCout getCentreCout() { return centreCout; }
    public void setCentreCout(CentreCout centreCout) { this.centreCout = centreCout; }

    public Year getAnnee() { return annee; }
    public void setAnnee(Year annee) { this.annee = annee; }

    public BigDecimal getMontantAlloue() { return montantAlloue; }
    public void setMontantAlloue(BigDecimal montantAlloue) { this.montantAlloue = montantAlloue; }

    public BigDecimal getMontantEngage() { return montantEngage; }
    public void setMontantEngage(BigDecimal montantEngage) { this.montantEngage = montantEngage; }

    public BigDecimal getMontantConsomme() { return montantConsomme; }
    public void setMontantConsomme(BigDecimal montantConsomme) { this.montantConsomme = montantConsomme; }

    public boolean isActif() { return actif; }
    public void setActif(boolean actif) { this.actif = actif; }

    public BigDecimal getMontantDisponible() {
        return montantAlloue.subtract(montantEngage);
    }
}
