package mg.itu.rh.achat.port;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.stock.service.StockService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Adaptateur du port achats vers le schéma M5 de stock.
 */
@Component
@RequiredArgsConstructor
public class StockPortStub implements StockQueryPort, DispatchService {

    private final JdbcTemplate jdbc;
    private final StockService stockService;

    @Override
    public BigDecimal disponible(Long idArticle, Long idDepot) {
        if (idArticle == null) return BigDecimal.ZERO;
        return jdbc.queryForObject("""
                SELECT COALESCE(SUM(quantite_disponible), 0)
                FROM vue_stock_disponible
                WHERE id_article = ? AND (CAST(? AS BIGINT) IS NULL OR id_depot = ?)
                """, BigDecimal.class, idArticle, idDepot, idDepot);
    }

    @Override
    public BigDecimal quantiteQuarantaine(Long idArticle) {
        if (idArticle == null) return BigDecimal.ZERO;
        return jdbc.queryForObject("""
                SELECT COALESCE(SUM(quantite_quarantaine), 0)
                FROM vue_stock_disponible WHERE id_article = ?
                """, BigDecimal.class, idArticle);
    }

    @Override
    @Transactional
    public void dispatcher(Long idDA, Map<Long, BigDecimal> quantitesParArticle) {
        quantitesParArticle.forEach((idArticle, quantite) -> {
            if (idArticle == null || quantite == null || quantite.signum() <= 0) {
                throw new IllegalArgumentException("Article et quantité positive obligatoires");
            }

            List<DepotDisponible> depots = jdbc.query("""
                    SELECT id_depot, quantite_disponible
                    FROM vue_stock_disponible
                    WHERE id_article = ? AND quantite_disponible > 0
                    ORDER BY id_depot
                    """, (rs, row) -> new DepotDisponible(rs.getLong("id_depot"),
                    rs.getBigDecimal("quantite_disponible")), idArticle);
            BigDecimal disponibleTotal = depots.stream().map(DepotDisponible::quantite)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (quantite.compareTo(disponibleTotal) > 0) {
                throw new IllegalStateException("Stock insuffisant pour l'article " + idArticle);
            }

            BigDecimal restant = quantite;
            for (DepotDisponible depot : depots) {
                if (restant.signum() <= 0) break;
                BigDecimal sortie = restant.min(depot.quantite());
                stockService.dispatchDa(idDA, idArticle, depot.id(), sortie,
                        "Distribution de la demande d'achat " + idDA);
                restant = restant.subtract(sortie);
            }
        });
    }

    private record DepotDisponible(Long id, BigDecimal quantite) {}
}
