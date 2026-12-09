package mg.itu.rh.stock.port;

import java.math.BigDecimal;

/** Interface d'intégration vers le module M1, qui est responsable de la création des DA. */
public interface DemandeAchatPort {
    Long creerAutomatique(Long articleId, BigDecimal quantite);
}
