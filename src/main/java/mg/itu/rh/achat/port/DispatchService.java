package mg.itu.rh.achat.port;

import java.math.BigDecimal;
import java.util.Map;

/** Fourni par M5 : sortie de stock vers le demandeur. Cle = id article, valeur = quantite a sortir. */
public interface DispatchService {
    void dispatcher(Long idDA, Map<Long, BigDecimal> quantitesParArticle);
}
