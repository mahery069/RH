package mg.itu.rh.temps.repository;

import mg.itu.rh.temps.model.AnomaliePointage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface AnomaliePointageRepository extends JpaRepository<AnomaliePointage, Long> {
    List<AnomaliePointage> findByEmployeIdOrderByDateDetectionDesc(Long employeId);
    List<AnomaliePointage> findByDateBetween(LocalDate debut, LocalDate fin);
    List<AnomaliePointage> findByStatut(AnomaliePointage.Statut statut);
    boolean existsByEmployeIdAndDateAndType(Long employeId, LocalDate date, AnomaliePointage.TypeAnomalie type);
    boolean existsByEmployeIdAndDateBetweenAndType(Long employeId, LocalDate debut, LocalDate fin,
                                                   AnomaliePointage.TypeAnomalie type);
    List<AnomaliePointage> findByPointageIdAndTypeAndStatut(Long pointageId,
                                                            AnomaliePointage.TypeAnomalie type,
                                                            AnomaliePointage.Statut statut);
}
