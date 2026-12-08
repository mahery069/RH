package mg.itu.rh.contrat.model;

import jakarta.persistence.*;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;

@Entity
@Table(name = "type_contrat")
@NoArgsConstructor
public class TypeContrat extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @Column(nullable = false, length = 100)
    private String libelle;

    @Column(name = "a_date_fin")
    private Boolean aDateFin;

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getLibelle() { return libelle; }
    public void setLibelle(String libelle) { this.libelle = libelle; }

    public Boolean getADateFin() { return aDateFin; }
    public void setADateFin(Boolean aDateFin) { this.aDateFin = aDateFin; }
}
