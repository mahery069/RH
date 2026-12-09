package mg.itu.rh.socle.model;

import jakarta.persistence.*;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "sequence_numerotation")
@NoArgsConstructor
public class SequenceNumerotation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String codeType; // ex: DA, BC, BR, FAC, PAI

    @Column(nullable = false)
    private Integer prefixeAnnee; // ex: 26 pour 2026

    @Column(nullable = false)
    private Long compteur = 0L;

    @Column(nullable = false, length = 10)
    private String format = "%06d"; // format du compteur, ex: 000001

    @Column(nullable = false)
    private boolean actif = true;

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCodeType() { return codeType; }
    public void setCodeType(String codeType) { this.codeType = codeType; }

    public Integer getPrefixeAnnee() { return prefixeAnnee; }
    public void setPrefixeAnnee(Integer prefixeAnnee) { this.prefixeAnnee = prefixeAnnee; }

    public Long getCompteur() { return compteur; }
    public void setCompteur(Long compteur) { this.compteur = compteur; }

    public String getFormat() { return format; }
    public void setFormat(String format) { this.format = format; }

    public boolean isActif() { return actif; }
    public void setActif(boolean actif) { this.actif = actif; }

    public String genererNumero() {
        compteur++;
        return String.format("%s%d%s", codeType, prefixeAnnee, String.format(format, compteur));
    }
}
