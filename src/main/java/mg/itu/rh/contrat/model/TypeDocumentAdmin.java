package mg.itu.rh.contrat.model;

import jakarta.persistence.*;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;

@Entity
@Table(name = "type_document_admin")
@NoArgsConstructor
public class TypeDocumentAdmin extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String code;

    @Column(nullable = false, length = 100)
    private String libelle;

    @Column(nullable = false)
    private Boolean obligatoire;

    @Column(name = "duree_validite_mois")
    private Integer dureeValiditeMois;

    @Column(nullable = false)
    private Boolean confidentiel;

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getLibelle() { return libelle; }
    public void setLibelle(String libelle) { this.libelle = libelle; }

    public Boolean getObligatoire() { return obligatoire; }
    public void setObligatoire(Boolean obligatoire) { this.obligatoire = obligatoire; }

    public Integer getDureeValiditeMois() { return dureeValiditeMois; }
    public void setDureeValiditeMois(Integer dureeValiditeMois) { this.dureeValiditeMois = dureeValiditeMois; }

    public Boolean getConfidentiel() { return confidentiel; }
    public void setConfidentiel(Boolean confidentiel) { this.confidentiel = confidentiel; }
}
