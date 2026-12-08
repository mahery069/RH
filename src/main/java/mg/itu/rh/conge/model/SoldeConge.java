package mg.itu.rh.conge.model;

import jakarta.persistence.*;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "solde_conge", uniqueConstraints = @UniqueConstraint(columnNames = {"id_employe", "id_type_conge", "annee"}))
@NoArgsConstructor
public class SoldeConge extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_employe", nullable = false)
    private mg.itu.rh.contrat.model.Employe employe;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_type_conge", nullable = false)
    private TypeConge typeConge;

    @Column(nullable = false)
    private Integer annee;

    @Column(name = "solde_initial", nullable = false, precision = 5, scale = 2)
    private BigDecimal soldeInitial;

    @Column(name = "solde_actuel", nullable = false, precision = 5, scale = 2)
    private BigDecimal soldeActuel;

    @Column(name = "report_max_jours")
    private Integer reportMaxJours;

    @Column(name = "report_expire_le")
    private LocalDate reportExpireLe;

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public mg.itu.rh.contrat.model.Employe getEmploye() { return employe; }
    public void setEmploye(mg.itu.rh.contrat.model.Employe employe) { this.employe = employe; }

    public TypeConge getTypeConge() { return typeConge; }
    public void setTypeConge(TypeConge typeConge) { this.typeConge = typeConge; }

    public Integer getAnnee() { return annee; }
    public void setAnnee(Integer annee) { this.annee = annee; }

    public BigDecimal getSoldeInitial() { return soldeInitial; }
    public void setSoldeInitial(BigDecimal soldeInitial) { this.soldeInitial = soldeInitial; }

    public BigDecimal getSoldeActuel() { return soldeActuel; }
    public void setSoldeActuel(BigDecimal soldeActuel) { this.soldeActuel = soldeActuel; }

    public Integer getReportMaxJours() { return reportMaxJours; }
    public void setReportMaxJours(Integer reportMaxJours) { this.reportMaxJours = reportMaxJours; }

    public LocalDate getReportExpireLe() { return reportExpireLe; }
    public void setReportExpireLe(LocalDate reportExpireLe) { this.reportExpireLe = reportExpireLe; }
}
