package mg.itu.rh.assistant.repository;

import mg.itu.rh.assistant.model.BriefingManager;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;

public interface BriefingManagerRepository extends JpaRepository<BriefingManager, Long> {
    Optional<BriefingManager> findByManagerIdAndSemaine(Long managerId, LocalDate semaine);
}
