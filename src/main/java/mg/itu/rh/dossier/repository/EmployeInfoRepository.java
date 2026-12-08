package mg.itu.rh.dossier.repository;

import mg.itu.rh.dossier.model.EmployeInfo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EmployeInfoRepository extends JpaRepository<EmployeInfo, Long> {
    Optional<EmployeInfo> findByEmployeId(Long employeId);
}
