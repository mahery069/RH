package mg.itu.rh.temps.repository;

import mg.itu.rh.temps.model.PlanningException;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface PlanningExceptionRepository extends JpaRepository<PlanningException, Long> {
    List<PlanningException> findByEmployeIdAndDateBetween(Long employeId, LocalDate debut, LocalDate fin);
    List<PlanningException> findAllByOrderByDateAsc();
    java.util.Optional<PlanningException> findByEmployeIdAndDate(Long employeId, LocalDate date);
}
