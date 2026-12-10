package mg.itu.rh.stock.repository;

import mg.itu.rh.stock.model.Article;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ArticleRepository extends JpaRepository<Article, Long>, JpaSpecificationExecutor<Article> {

    List<Article> findByEstMatierePremiere(boolean estMatierePremiere);

    Article findByDesignation(String designation);

    @Query("SELECT a FROM Article a WHERE a.stockDisponible < a.seuilMinimum")
    List<Article> findArticlesEnRupture();

    @Query("SELECT SUM(a.stockDisponible * a.prixUnitaireMoyen) FROM Article a")
    java.math.BigDecimal sumValeurStockDisponible();

    @Query("SELECT SUM(a.stockQuarantaine * a.prixUnitaireMoyen) FROM Article a")
    java.math.BigDecimal sumValeurStockQuarantaine();
}
