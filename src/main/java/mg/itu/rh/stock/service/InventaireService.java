package mg.itu.rh.stock.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.stock.model.Article;
import mg.itu.rh.stock.model.MouvementStock;
import mg.itu.rh.stock.repository.ArticleRepository;
import mg.itu.rh.stock.repository.MouvementStockRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class InventaireService {

    private final MouvementStockRepository mouvementRepo;
    private final ArticleRepository articleRepo;
    private final StockService stockService;
    private final JdbcTemplate jdbc;

    @Transactional
    public boolean creerMouvementCorrectif(Long idArticle, Integer quantite, String motif) {
        if (quantite == null || quantite == 0) {
            throw new RegleMetierException("La quantité ne peut pas être nulle");
        }
        articleRepo.findById(idArticle)
                .orElseThrow(() -> new RegleMetierException("Article non trouvé"));
        Long depotId = depotAjustement();
        return stockService.mouvement(new StockService.MouvementForm(idArticle, depotId,
                BigDecimal.valueOf(Math.abs((long) quantite)), null, null, null,
                "AJUSTEMENT", quantite > 0 ? "ENTREE" : "SORTIE", motif));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> effectuerInventaire() {
        List<Article> articles = articleRepo.findAll();
        BigDecimal stockTotalDisponible = articles.stream()
                .map(Article::getStockDisponible).map(InventaireService::valeurOuZero)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal stockTotalQuarantaine = articles.stream()
                .map(Article::getStockQuarantaine).map(InventaireService::valeurOuZero)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Object> resultat = new HashMap<>();
        resultat.put("totalArticles", articles.size());
        resultat.put("articlesEnRupture", articles.stream().filter(Article::estEnRupture).count());
        resultat.put("stockTotalDisponible", stockTotalDisponible);
        resultat.put("stockTotalQuarantaine", stockTotalQuarantaine);
        resultat.put("stockTotal", stockTotalDisponible.add(stockTotalQuarantaine));
        return resultat;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getInventaireParArticle(Long idArticle) {
        Article article = articleRepo.findById(idArticle)
                .orElseThrow(() -> new RegleMetierException("Article non trouvé"));

        Map<String, Object> resultat = new HashMap<>();
        resultat.put("article", article);
        resultat.put("stockDisponible", valeurOuZero(article.getStockDisponible()));
        resultat.put("stockQuarantaine", valeurOuZero(article.getStockQuarantaine()));
        resultat.put("stockTotal", article.stockTotal());
        resultat.put("enRupture", article.estEnRupture());
        resultat.put("mouvements", mouvementRepo.findByArticleId(idArticle));
        return resultat;
    }

    @Transactional(readOnly = true)
    public List<Article> getArticlesEnRupture() {
        return articleRepo.findAllById(articleRepo.findIdsArticlesEnRupture());
    }

    private Long depotAjustement() {
        return jdbc.query("""
                SELECT id FROM depot WHERE actif = true AND type <> 'QUARANTAINE'
                ORDER BY CASE type WHEN 'MAGASIN' THEN 0 ELSE 1 END, id LIMIT 1
                """, (rs, row) -> rs.getLong(1)).stream().findFirst()
                .orElseThrow(() -> new RegleMetierException("Aucun dépôt actif n'est configuré"));
    }

    private static BigDecimal valeurOuZero(BigDecimal valeur) {
        return valeur == null ? BigDecimal.ZERO : valeur;
    }
}
