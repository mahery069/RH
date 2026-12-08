package mg.itu.rh.embauche.repository;

import mg.itu.rh.embauche.model.ConditionEmbauche;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ConditionEmbaucheRepository extends JpaRepository<ConditionEmbauche, Long> {

    List<ConditionEmbauche> findByActifTrueOrderByOrdreAscIdAsc();

    List<ConditionEmbauche> findAllByOrderByActifDescOrdreAscIdAsc();

    boolean existsByCodeIgnoreCase(String code);
}