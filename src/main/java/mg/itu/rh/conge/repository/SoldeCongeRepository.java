package mg.itu.rh.conge.repository;

import mg.itu.rh.conge.model.SoldeConge;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.math.BigDecimal;
import java.time.LocalDate;

public interface SoldeCongeRepository extends JpaRepository<SoldeConge, Long> {
    List<SoldeConge> findByEmployeIdOrderByAnneeDesc(Long employeId);
    List<SoldeConge> findByAnnee(Integer annee);
    List<SoldeConge> findByReportExpireLeLessThanEqualAndSoldeActuelGreaterThan(LocalDate date, BigDecimal solde);
    Optional<SoldeConge> findByEmployeIdAndTypeCongeIdAndAnnee(Long employeId, Long typeCongeId, Integer annee);
}
