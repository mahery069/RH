package mg.itu.rh.temps.repository;

import mg.itu.rh.temps.model.AppareilEmploye;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AppareilEmployeRepository extends JpaRepository<AppareilEmploye, Long> {
    List<AppareilEmploye> findByEmployeIdAndStatut(Long employeId, AppareilEmploye.Statut statut);
    Optional<AppareilEmploye> findByIdentifiantHash(String identifiantHash);
}
