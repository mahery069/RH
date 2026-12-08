package mg.itu.rh.recrutement.repository;

import mg.itu.rh.recrutement.model.Evaluation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EvaluationRepository extends JpaRepository<Evaluation, Long> {
    boolean existsByEntretienIdAndEvaluateurId(Long idEntretien, Long idEvaluateur);
    boolean existsByEntretienCandidatureId(Long idCandidature);
    List<Evaluation> findByEntretienCandidatureIdOrderByIdAsc(Long idCandidature);
}
