package mg.itu.rh.temps.repository;

import mg.itu.rh.temps.model.RegimeJour;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RegimeJourRepository extends JpaRepository<RegimeJour, Long> {
    List<RegimeJour> findByRegimeId(Long regimeId);
}
