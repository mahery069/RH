package mg.itu.rh.stock.port;

import java.math.BigDecimal;

public interface StockQueryPort {
    BigDecimal disponible(Long articleId, Long depotId);
    BigDecimal reserve(Long articleId, Long depotId);
    BigDecimal commande(Long articleId);
    BigDecimal quarantaine(Long articleId, Long depotId);
}
