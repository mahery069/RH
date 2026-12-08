package mg.itu.rh.contrat.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import mg.itu.rh.contrat.model.AlerteContrat;

public interface AlerteContratRepository extends JpaRepository<AlerteContrat, Long> {

    boolean existsByContratIdAndJoursRestants(Long contratId, int joursRestants);
}
