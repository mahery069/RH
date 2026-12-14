package mg.itu.rh.stock.repository;

import mg.itu.rh.stock.model.Article;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ArticleRepository extends JpaRepository<Article, Long>, JpaSpecificationExecutor<Article> {

    @Query("SELECT a FROM Article a WHERE (:estMatierePremiere = true AND a.type = 'MATIERE_PREMIERE') "
            + "OR (:estMatierePremiere = false AND a.type <> 'MATIERE_PREMIERE')")
    List<Article> findByEstMatierePremiere(boolean estMatierePremiere);

    Article findByDesignation(String designation);

    @Query(value = """
            SELECT DISTINCT a.id
            FROM article a
            JOIN vue_stock_disponible v ON v.id_article = a.id
            WHERE a.stock_min IS NOT NULL AND v.quantite_disponible < a.stock_min
            """, nativeQuery = true)
    List<Long> findIdsArticlesEnRupture();

    @Query(value = """
            SELECT COALESCE(SUM(v.quantite_disponible * COALESCE(sv.cump, 0)), 0)
            FROM vue_stock_disponible v
            LEFT JOIN stock_valorisation sv ON sv.id_article = v.id_article
            """, nativeQuery = true)
    java.math.BigDecimal sumValeurStockDisponible();

    @Query(value = """
            SELECT COALESCE(SUM(v.quantite_quarantaine * COALESCE(sv.cump, 0)), 0)
            FROM vue_stock_disponible v
            LEFT JOIN stock_valorisation sv ON sv.id_article = v.id_article
            """, nativeQuery = true)
    java.math.BigDecimal sumValeurStockQuarantaine();
}
