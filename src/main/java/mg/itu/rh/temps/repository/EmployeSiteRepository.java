package mg.itu.rh.temps.repository;

import mg.itu.rh.temps.model.EmployeSite;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface EmployeSiteRepository extends JpaRepository<EmployeSite, Long> {
    List<EmployeSite> findByEmployeIdAndDateDebutLessThanEqual(Long employeId, LocalDate date);
    List<EmployeSite> findByEmployeIdOrderByDateDebutDesc(Long employeId);
    boolean existsBySiteIdAndDateDebutBefore(Long siteId, LocalDate date);
}
