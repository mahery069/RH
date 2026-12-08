package mg.itu.rh.socle.model;

import jakarta.persistence.*;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;

@Entity
@Table(name = "parametre_systeme")
@NoArgsConstructor
public class ParametreSysteme extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 60)
    private String code;

    @Column(nullable = false, length = 200)
    private String valeur;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_valeur", nullable = false, length = 20)
    private TypeValeur typeValeur;

    @Column(length = 255)
    private String description;

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getValeur() { return valeur; }
    public void setValeur(String valeur) { this.valeur = valeur; }

    public TypeValeur getTypeValeur() { return typeValeur; }
    public void setTypeValeur(TypeValeur typeValeur) { this.typeValeur = typeValeur; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}