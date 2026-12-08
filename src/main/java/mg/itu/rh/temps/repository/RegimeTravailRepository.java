package mg.itu.rh.temps.repository;

import mg.itu.rh.temps.model.RegimeTravail;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RegimeTravailRepository extends JpaRepository<RegimeTravail, Long> {
    Optional<RegimeTravail> findByCode(String code);
    List<RegimeTravail> findByActifTrue();
}
