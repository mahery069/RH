package mg.itu.rh.embauche.model;

import jakarta.persistence.*;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Reponse oui / non du candidat. Libelle et caractere obligatoire copies au
 * moment de la proposition.
 */
@Entity
@Table(name = "reponse_condition")
@NoArgsConstructor
public class ReponseCondition {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_proposition", nullable = false)
    private PropositionEmbauche proposition;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_condition", nullable = false)
    private ConditionEmbauche condition;

    @Column(nullable = false, length = 255)
    private String libelle;

    @Column(nullable = false)
    private boolean obligatoire;

    /** null tant que le candidat n'a pas repondu. */
    private Boolean reponse;

    @Column(name = "date_reponse")
    private LocalDateTime dateReponse;

    public boolean isBloquante() {
        return obligatoire && Boolean.FALSE.equals(reponse);
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public PropositionEmbauche getProposition() { return proposition; }
    public void setProposition(PropositionEmbauche proposition) { this.proposition = proposition; }

    public ConditionEmbauche getCondition() { return condition; }
    public void setCondition(ConditionEmbauche condition) { this.condition = condition; }

    public String getLibelle() { return libelle; }
    public void setLibelle(String libelle) { this.libelle = libelle; }

    public boolean isObligatoire() { return obligatoire; }
    public void setObligatoire(boolean obligatoire) { this.obligatoire = obligatoire; }

    public Boolean getReponse() { return reponse; }
    public void setReponse(Boolean reponse) { this.reponse = reponse; }

    public LocalDateTime getDateReponse() { return dateReponse; }
    public void setDateReponse(LocalDateTime dateReponse) { this.dateReponse = dateReponse; }
}