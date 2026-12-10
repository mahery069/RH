package mg.itu.rh.stock.repository;

import mg.itu.rh.stock.model.MouvementStock;
import mg.itu.rh.stock.model.TypeMouvementStock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface MouvementStockRepository extends JpaRepository<MouvementStock, Long>, JpaSpecificationExecutor<MouvementStock> {

    List<MouvementStock> findByType(TypeMouvementStock type);

    List<MouvementStock> findByDateMouvementBetween(LocalDateTime debut, LocalDateTime fin);

    List<MouvementStock> findByArticleId(Long articleId);

    @Query("SELECT SUM(m.quantite) FROM MouvementStock m WHERE m.article.id = :articleId AND m.type = :type")
    BigDecimal sumQuantiteByArticleAndType(@Param("articleId") Long articleId,
                                           @Param("type") TypeMouvementStock type);
}
