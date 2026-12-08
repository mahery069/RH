package mg.itu.rh.contrat.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public class ContratForm {
    private Long employeId;
    private Long typeContratId;
    private Long contratPrecedentId;
    private LocalDate dateDebut;
    private LocalDate dateFin;
    private BigDecimal salaireBase;

    // Getters and Setters
    public Long getEmployeId() { return employeId; }
    public void setEmployeId(Long employeId) { this.employeId = employeId; }

    public Long getTypeContratId() { return typeContratId; }
    public void setTypeContratId(Long typeContratId) { this.typeContratId = typeContratId; }

    public Long getContratPrecedentId() { return contratPrecedentId; }
    public void setContratPrecedentId(Long contratPrecedentId) { this.contratPrecedentId = contratPrecedentId; }

    public LocalDate getDateDebut() { return dateDebut; }
    public void setDateDebut(LocalDate dateDebut) { this.dateDebut = dateDebut; }

    public LocalDate getDateFin() { return dateFin; }
    public void setDateFin(LocalDate dateFin) { this.dateFin = dateFin; }

    public BigDecimal getSalaireBase() { return salaireBase; }
    public void setSalaireBase(BigDecimal salaireBase) { this.salaireBase = salaireBase; }
}
