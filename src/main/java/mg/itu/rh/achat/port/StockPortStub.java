package mg.itu.rh.achat.port;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.stock.model.Article;
import mg.itu.rh.stock.repository.ArticleRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

/**
 * Stub M5 : en attendant le module Stock (Sandria), le disponible est lu dans article.stock_disponible
 * et le dispatch decremente ce stock. A remplacer par l'implementation M5 (supprimer ce @Component).
 */
@Component
@RequiredArgsConstructor
public class StockPortStub implements StockQueryPort, DispatchService {

    private final ArticleRepository articleRepo;

    @Override
    public BigDecimal disponible(Long idArticle, Long idDepot) {
        if (idArticle == null) return BigDecimal.ZERO;
        return articleRepo.findById(idArticle)
                .map(a -> BigDecimal.valueOf(a.getStockDisponible() == null ? 0 : a.getStockDisponible()))
                .orElse(BigDecimal.ZERO);
    }

    @Override
    public BigDecimal quantiteQuarantaine(Long idArticle) {
        if (idArticle == null) return BigDecimal.ZERO;
        return articleRepo.findById(idArticle)
                .map(a -> BigDecimal.valueOf(a.getStockQuarantaine() == null ? 0 : a.getStockQuarantaine()))
                .orElse(BigDecimal.ZERO);
    }

    @Override
    @Transactional
    public void dispatcher(Long idDA, Map<Long, BigDecimal> quantitesParArticle) {
        quantitesParArticle.forEach((idArticle, qte) -> {
            Article a = articleRepo.findById(idArticle)
                    .orElseThrow(() -> new IllegalArgumentException("Article introuvable : " + idArticle));
            int sortie = qte.setScale(0, RoundingMode.UP).intValue();
            int dispo = a.getStockDisponible() == null ? 0 : a.getStockDisponible();
            if (sortie > dispo) {
                throw new IllegalStateException("Stock insuffisant pour " + a.getDesignation());
            }
            a.setStockDisponible(dispo - sortie);
            articleRepo.save(a);
        });
    }
}
