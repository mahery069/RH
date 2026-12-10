package mg.itu.rh.achat.port;

import java.math.BigDecimal;

/** Fourni par M5 (stock). Implementation provisoire : StockPortStub (lit article.stock_disponible). */
public interface StockQueryPort {
    BigDecimal disponible(Long idArticle, Long idDepot);
    BigDecimal quantiteQuarantaine(Long idArticle);
}
