package mg.itu.rh.temps.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "jeton_qr_utilise")
@Getter
@Setter
@NoArgsConstructor
public class JetonQrUtilise {

    @Id
    @Column(name = "nonce", nullable = false)
    private String nonce;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_employe", nullable = false)
    private mg.itu.rh.contrat.model.Employe employe;

    @Column(name = "date_utilisation", nullable = false)
    private LocalDateTime dateUtilisation;
}
