package mg.itu.rh.temps.repository;

import mg.itu.rh.temps.model.EmployeRegime;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmployeRegimeRepository extends JpaRepository<EmployeRegime, Long> {
    List<EmployeRegime> findByEmployeIdOrderByDateDebutDesc(Long employeId);
    boolean existsByRegimeIdAndDateDebutBefore(Long regimeId, LocalDate date);
    @Query("""
        select er from EmployeRegime er
        where er.employe.id = :employeId
          and er.dateDebut <= :date
          and (er.dateFin is null or er.dateFin >= :date)
        """)
    Optional<EmployeRegime> trouverRegimeActif(@Param("employeId") Long employeId, @Param("date") LocalDate date);
}
