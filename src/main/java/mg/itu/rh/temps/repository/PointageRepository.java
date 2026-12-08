package mg.itu.rh.temps.repository;

import mg.itu.rh.temps.model.Pointage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Collection;

public interface PointageRepository extends JpaRepository<Pointage, Long> {
    List<Pointage> findByEmployeIdOrderByDatePointageDesc(Long employeId);
    Optional<Pointage> findByEmployeIdAndDatePointage(Long employeId, LocalDate date);
    Optional<Pointage> findFirstByEmployeIdAndDatePointageAndHeureSortieIsNullOrderByHeureEntreeDesc(Long employeId, LocalDate date);
    List<Pointage> findByEmployeIdAndDatePointageBetweenOrderByDatePointageAscHeureEntreeAsc(Long employeId, LocalDate debut, LocalDate fin);
    List<Pointage> findByDatePointageBetween(LocalDate debut, LocalDate fin);
    List<Pointage> findByStatut(Pointage.Statut statut);
}
