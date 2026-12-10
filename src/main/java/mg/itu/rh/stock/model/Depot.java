package mg.itu.rh.stock.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;

@Entity
@Table(name = "depot")
@NoArgsConstructor
@Data
@EqualsAndHashCode(callSuper = false)
public class Depot extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String code;

    @Column(nullable = false, length = 150)
    private String libelle;

    @Column(nullable = false, length = 20)
    private String type = "MAGASIN";

    @Column(name = "est_actif", nullable = false)
    private boolean actif = true;

    public Depot(String code, String libelle, String type) {
        this.code = code;
        this.libelle = libelle;
        this.type = type;
    }
}