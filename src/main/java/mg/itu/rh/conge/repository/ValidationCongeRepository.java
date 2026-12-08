package mg.itu.rh.conge.repository;

import mg.itu.rh.conge.model.ValidationConge;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.time.Instant;

public interface ValidationCongeRepository extends JpaRepository<ValidationConge, Long> {
    List<ValidationConge> findByDemandeIdOrderByDateDecisionAsc(Long demandeId);
    List<ValidationConge> findByAutomatiqueTrueAndDecisionAndDemandeEmployeIdAndDateDecisionGreaterThanEqualAndDateDecisionLessThan(
            ValidationConge.Decision decision, Long employeId, Instant debut, Instant fin);
}
