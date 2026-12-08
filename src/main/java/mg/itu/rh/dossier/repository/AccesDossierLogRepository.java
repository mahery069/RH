package mg.itu.rh.dossier.repository;

import mg.itu.rh.dossier.model.AccesDossierLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface AccesDossierLogRepository extends JpaRepository<AccesDossierLog, Long> {
    List<AccesDossierLog> findByUtilisateurIdOrderByDateHeureDesc(Long utilisateurId);
    List<AccesDossierLog> findByEmployeIdOrderByDateHeureDesc(Long employeId);
    List<AccesDossierLog> findByDateHeureAfter(LocalDateTime date);
}
