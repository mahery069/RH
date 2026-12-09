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

    /** Etapes en attente pour un role, uniquement celles qui sont l'etape courante (plus petit niveau en attente) de leur document. */
    @Query("SELECT a FROM ApprovalStep a WHERE a.documentType = :documentType AND a.roleRequis IN :roles "
            + "AND a.decision = mg.itu.rh.socle.model.ApprovalStep.Decision.EN_ATTENTE "
            + "AND a.level = (SELECT MIN(b.level) FROM ApprovalStep b WHERE b.documentType = a.documentType "
            + "AND b.documentId = a.documentId AND b.decision = mg.itu.rh.socle.model.ApprovalStep.Decision.EN_ATTENTE) "
            + "ORDER BY a.createdAt")
    List<ApprovalStep> findEtapesCourantesPourRoles(@Param("documentType") String documentType,
                                                    @Param("roles") java.util.Collection<String> roles);
}
