package mg.itu.rh.socle.repository;

import mg.itu.rh.socle.model.ApprovalStep;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ApprovalStepRepository extends JpaRepository<ApprovalStep, Long> {

    List<ApprovalStep> findByDocumentTypeAndDocumentIdOrderByLevel(String documentType, Long documentId);

    Optional<ApprovalStep> findByDocumentTypeAndDocumentIdAndLevelAndDecision(
            String documentType, Long documentId, Integer level, ApprovalStep.Decision decision);

    @Query("SELECT a FROM ApprovalStep a WHERE a.documentType = :documentType AND a.documentId = :documentId AND a.decision = mg.itu.rh.socle.model.ApprovalStep.Decision.EN_ATTENTE ORDER BY a.level")
    List<ApprovalStep> findPendingSteps(@Param("documentType") String documentType, @Param("documentId") Long documentId);
}
