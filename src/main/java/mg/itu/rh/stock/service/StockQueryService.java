package mg.itu.rh.stock.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.stock.port.StockQueryPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class StockQueryService implements StockQueryPort {

    private final JdbcTemplate jdbc;

    @Override
    public BigDecimal disponible(Long articleId, Long depotId) {
        if (articleId == null || depotId == null) return BigDecimal.ZERO;
        return jdbc.query("""
                SELECT quantite_disponible FROM vue_stock_disponible
                WHERE id_article = ? AND id_depot = ?
                """, (rs, row) -> rs.getBigDecimal(1), articleId, depotId).stream()
                .findFirst().orElse(BigDecimal.ZERO);
    }

    @Override
    public BigDecimal reserve(Long articleId, Long depotId) {
        if (articleId == null) return BigDecimal.ZERO;
        String sql = depotId == null
                ? "SELECT COALESCE(sum(quantite_reservee), 0) FROM vue_stock_disponible WHERE id_article = ?"
                : "SELECT COALESCE(quantite_reservee, 0) FROM vue_stock_disponible WHERE id_article = ? AND id_depot = ?";
        return depotId == null
                ? jdbc.queryForObject(sql, BigDecimal.class, articleId)
                : jdbc.queryForObject(sql, BigDecimal.class, articleId, depotId);
    }

    @Override
    public BigDecimal commande(Long articleId) {
        if (articleId == null) return BigDecimal.ZERO;
        return BigDecimal.ZERO;
    }

    @Override
    public BigDecimal quarantaine(Long articleId, Long depotId) {
        if (articleId == null) return BigDecimal.ZERO;
        String sql = depotId == null
                ? "SELECT COALESCE(sum(quantite_quarantaine), 0) FROM vue_stock_disponible WHERE id_article = ?"
                : "SELECT COALESCE(quantite_quarantaine, 0) FROM vue_stock_disponible WHERE id_article = ? AND id_depot = ?";
        return depotId == null
                ? jdbc.queryForObject(sql, BigDecimal.class, articleId)
                : jdbc.queryForObject(sql, BigDecimal.class, articleId, depotId);
    }
}
