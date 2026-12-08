package mg.itu.rh.temps.repository;

import mg.itu.rh.temps.model.ClotureTemps;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ClotureTempsRepository extends JpaRepository<ClotureTemps, Long> {
    Optional<ClotureTemps> findByAnneeAndMois(Integer annee, Integer mois);
}
