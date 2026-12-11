package mg.itu.rh.fournisseur.repository;

import mg.itu.rh.fournisseur.model.FournisseurArticle;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FournisseurArticleRepository extends JpaRepository<FournisseurArticle, Long> {
    List<FournisseurArticle> findByFournisseurId(Long idFournisseur);
    List<FournisseurArticle> findByIdArticle(Long idArticle);
    Optional<FournisseurArticle> findByFournisseurIdAndIdArticle(Long idFournisseur, Long idArticle);
}
