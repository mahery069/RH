package mg.itu.rh.embauche.model;

import jakarta.persistence.*;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;

/**
 * Condition du catalogue RH (E04). Une condition n'est jamais supprimee : on la
 * desactive.
 */
@Entity
@Table(name = "condition_embauche")
@NoArgsConstructor
public class ConditionEmbauche extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Column(nullable = false, length = 255)
    private String libelle;

    @Column(nullable = false)
    private boolean obligatoire = true;

    @Column(nullable = false)
    private boolean actif = true;

    @Column(nullable = false)
    private int ordre;

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getLibelle() { return libelle; }
    public void setLibelle(String libelle) { this.libelle = libelle; }

    public boolean isObligatoire() { return obligatoire; }
    public void setObligatoire(boolean obligatoire) { this.obligatoire = obligatoire; }

    public boolean isActif() { return actif; }
    public void setActif(boolean actif) { this.actif = actif; }

    public int getOrdre() { return ordre; }
    public void setOrdre(int ordre) { this.ordre = ordre; }
}