package mg.itu.rh.temps.repository;

import mg.itu.rh.temps.model.SiteTravail;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SiteTravailRepository extends JpaRepository<SiteTravail, Long> {
    List<SiteTravail> findByActifTrue();
    Optional<SiteTravail> findByNomIgnoreCase(String nom);
}
