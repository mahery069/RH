package mg.itu.rh.conge.repository;

import mg.itu.rh.conge.model.PeriodeBlocageConge;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface PeriodeBlocageCongeRepository extends JpaRepository<PeriodeBlocageConge, Long> {
    List<PeriodeBlocageConge> findByActifTrueAndDateDebutLessThanEqualAndDateFinGreaterThanEqual(
            LocalDate fin, LocalDate debut);
}
