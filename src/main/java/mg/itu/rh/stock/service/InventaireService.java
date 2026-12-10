package mg.itu.rh.stock.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.stock.model.Article;
import mg.itu.rh.stock.model.MouvementStock;
import mg.itu.rh.stock.model.TypeMouvementStock;
import mg.itu.rh.stock.repository.ArticleRepository;
import mg.itu.rh.stock.repository.MouvementStockRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class InventaireService {

    private final MouvementStockRepository mouvementRepo;
    private final ArticleRepository articleRepo;

    @Transactional
    public MouvementStock creerMouvementCorrectif(Long idArticle, Integer quantite, String motif) {
        Article article = articleRepo.findById(idArticle)
                .orElseThrow(() -> new IllegalArgumentException("Article non trouvé"));

        if (quantite == 0) {
            throw new IllegalArgumentException("La quantité ne peut pas être nulle");
        }

        MouvementStock mouvement = new MouvementStock();
        mouvement.setArticle(article);
        mouvement.setType(TypeMouvementStock.AJUSTEMENT);
        mouvement.setQuantite(Math.abs(quantite));
        mouvement.setDateMouvement(LocalDate.now());
        mouvement.setDocumentSource("INVENTAIRE");
        mouvement.setIdDocumentSource(null);
        mouvement.setMotif(motif);

        MouvementStock savedMouvement = mouvementRepo.save(mouvement);

        // Mettre à jour le stock de l'article
        Integer stockActuel = article.getStockDisponible();
        if (quantite > 0) {
            article.setStockDisponible(stockActuel + quantite);
        } else {
            article.setStockDisponible(Math.max(0, stockActuel + quantite));
        }
        articleRepo.save(article);

        return savedMouvement;
    }

    public Map<String, Object> effectuerInventaire() {
        Map<String, Object> resultat = new HashMap<>();
        
        List<Article> articles = articleRepo.findAll();
        int totalArticles = articles.size();
        int articlesEnRupture = (int) articles.stream().filter(Article::estEnRupture).count();
        
        Integer stockTotalDisponible = articles.stream()
                .map(Article::getStockDisponible)
                .reduce(0, Integer::sum);
        
        Integer stockTotalQuarantaine = articles.stream()
                .map(Article::getStockQuarantaine)
                .reduce(0, Integer::sum);

        resultat.put("totalArticles", totalArticles);
        resultat.put("articlesEnRupture", articlesEnRupture);
        resultat.put("stockTotalDisponible", stockTotalDisponible);
        resultat.put("stockTotalQuarantaine", stockTotalQuarantaine);
        resultat.put("stockTotal", stockTotalDisponible + stockTotalQuarantaine);

        return resultat;
    }

    public Map<String, Object> getInventaireParArticle(Long idArticle) {
        Article article = articleRepo.findById(idArticle)
                .orElseThrow(() -> new IllegalArgumentException("Article non trouvé"));

        Map<String, Object> resultat = new HashMap<>();
        resultat.put("article", article);
        resultat.put("stockDisponible", article.getStockDisponible());
        resultat.put("stockQuarantaine", article.getStockQuarantaine());
        resultat.put("stockTotal", article.stockTotal());
        resultat.put("enRupture", article.estEnRupture());

        // Récupérer les mouvements récents
        List<MouvementStock> mouvements = mouvementRepo.findByArticleId(idArticle);
        resultat.put("mouvements", mouvements);

        return resultat;
    }

    public List<Article> getArticlesEnRupture() {
        return articleRepo.findArticlesEnRupture();
    }
}
