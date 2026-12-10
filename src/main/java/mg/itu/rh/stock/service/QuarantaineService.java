package mg.itu.rh.stock.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class QuarantaineService {

    private final StockService stockService;
    private final JdbcTemplate jdbc;

    public void mettreEnQuarantaine(Long idArticle, Integer quantite, String motif) {
        if (idArticle == null || quantite == null || quantite <= 0) {
            throw new RegleMetierException("L'article et une quantité positive sont obligatoires");
        }
        Long depotId = jdbc.query("""
                SELECT id_depot FROM vue_stock_disponible
                WHERE id_article = ? AND quantite_disponible >= ?
                ORDER BY id_depot LIMIT 1
                """, (rs, row) -> rs.getLong(1), idArticle, BigDecimal.valueOf(quantite))
                .stream().findFirst()
                .orElseThrow(() -> new RegleMetierException("Stock disponible insuffisant pour la mise en quarantaine"));
        stockService.mettreEnQuarantaine(idArticle, depotId, BigDecimal.valueOf(quantite),
                motif, "QUARANTAINE", null, null);
    }

    public void libererQuarantaine(Long idArticle, Integer quantite, String motif) {
        if (idArticle == null || quantite == null || quantite <= 0) {
            throw new RegleMetierException("L'article et une quantité positive sont obligatoires");
        }
        List<Long> ids = jdbc.query("""
                SELECT id FROM quarantaine
                WHERE id_article = ? AND statut = 'EN_QUARANTAINE' AND quantite = ?
                ORDER BY id LIMIT 2
                """, (rs, row) -> rs.getLong(1), idArticle, BigDecimal.valueOf(quantite));
        if (ids.size() != 1) {
            throw new RegleMetierException("Sélectionnez une ligne de quarantaine dont la quantité correspond exactement");
        }
        stockService.deciderQuarantaine(ids.getFirst(), true, depotDestination(), motif);
    }

    public void libererUrgence(Long idArticle, Integer quantite, String motif) {
        libererQuarantaine(idArticle, quantite, "URGENCE : " + motif);
    }

    @Transactional(readOnly = true)
    public BigDecimal getStockQuarantaine(Long idArticle) {
        if (idArticle == null) return BigDecimal.ZERO;
        return jdbc.queryForObject("""
                SELECT COALESCE(SUM(quantite_quarantaine), 0)
                FROM vue_stock_disponible WHERE id_article = ?
                """, BigDecimal.class, idArticle);
    }

    private Long depotDestination() {
        return jdbc.query("""
                SELECT id FROM depot WHERE actif = true AND type <> 'QUARANTAINE'
                ORDER BY CASE type WHEN 'MAGASIN' THEN 0 ELSE 1 END, id LIMIT 1
                """, (rs, row) -> rs.getLong(1)).stream().findFirst()
                .orElseThrow(() -> new RegleMetierException("Aucun dépôt de destination actif n'est configuré"));
    }
}
