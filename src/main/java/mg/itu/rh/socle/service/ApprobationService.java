package mg.itu.rh.socle.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import mg.itu.rh.socle.model.ApprovalStep;
import mg.itu.rh.socle.model.RegleApprobation;
import mg.itu.rh.socle.repository.ApprovalStepRepository;
import mg.itu.rh.socle.repository.RegleApprobationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ApprobationService {

    private final ApprovalStepRepository approvalStepRepo;
    private final RegleApprobationRepository regleRepo;

    @Transactional
    public List<ApprovalStep> initialiserWorkflow(String typeDocument, Long documentId, BigDecimal montant) {
        // Récupérer les règles d'approbation applicables
        List<RegleApprobation> regles = regleRepo.findByTypeDocumentAndMontant(typeDocument, montant);
        
        if (regles.isEmpty()) {
            throw new IllegalStateException("Aucune règle d'approbation configurée pour " + typeDocument
                    + " (montant " + montant + " Ar). Voir /admin/regles-approbation.");
        }
        // Non cumulatif : seule la regle du plus haut niveau applicable est retenue
        boolean cumulatif = regles.stream().allMatch(RegleApprobation::isCumulatif);
        if (!cumulatif) {
            regles = List.of(regles.get(regles.size() - 1));
        }

        // Créer les étapes d'approbation
        for (RegleApprobation regle : regles) {
            ApprovalStep step = new ApprovalStep();
            step.setDocumentType(typeDocument);
            step.setDocumentId(documentId);
            step.setLevel(regle.getNiveau());
            step.setRoleRequis(regle.getRoleRequis());
            step.setDecision(ApprovalStep.Decision.EN_ATTENTE);
            approvalStepRepo.save(step);
        }

        return approvalStepRepo.findByDocumentTypeAndDocumentIdOrderByLevel(typeDocument, documentId);
    }

    @Transactional
    public ApprovalStep approuver(Long stepId, Long approverId, String commentaire) {
        ApprovalStep step = approvalStepRepo.findById(stepId)
                .orElseThrow(() -> new IllegalArgumentException("Étape d'approbation non trouvée"));

        if (step.getDecision() != ApprovalStep.Decision.EN_ATTENTE) {
            throw new IllegalStateException("Cette étape a déjà été traitée");
        }

        step.setDecision(ApprovalStep.Decision.APPROUVE);
        step.setApproverId(approverId);
        step.setCommentaire(commentaire);
        step.setDecidedAt(LocalDateTime.now());

        return approvalStepRepo.save(step);
    }

    @Transactional
    public ApprovalStep rejeter(Long stepId, Long approverId, String commentaire) {
        ApprovalStep step = approvalStepRepo.findById(stepId)
                .orElseThrow(() -> new IllegalArgumentException("Étape d'approbation non trouvée"));

        if (step.getDecision() != ApprovalStep.Decision.EN_ATTENTE) {
            throw new IllegalStateException("Cette étape a déjà été traitée");
        }

        if (commentaire == null || commentaire.trim().isEmpty()) {
            throw new IllegalArgumentException("Un motif est obligatoire pour un rejet");
        }

        step.setDecision(ApprovalStep.Decision.REJETE);
        step.setApproverId(approverId);
        step.setCommentaire(commentaire);
        step.setDecidedAt(LocalDateTime.now());

        return approvalStepRepo.save(step);
    }

    @Transactional
    public ApprovalStep renvoyer(Long stepId, Long approverId, String commentaire) {
        ApprovalStep step = approvalStepRepo.findById(stepId)
                .orElseThrow(() -> new IllegalArgumentException("Étape d'approbation non trouvée"));

        if (step.getDecision() != ApprovalStep.Decision.EN_ATTENTE) {
            throw new IllegalStateException("Cette étape a déjà été traitée");
        }

        step.setDecision(ApprovalStep.Decision.RENVOYE);
        step.setApproverId(approverId);
        step.setCommentaire(commentaire);
        step.setDecidedAt(LocalDateTime.now());

        return approvalStepRepo.save(step);
    }

    /**
     * Controle serveur : l'utilisateur a-t-il le role requis par l'etape, et n'est-il pas le createur ?
     * ADMIN peut decider a la place de n'importe quel role (secours), jamais sur son propre document.
     */
    public void verifierDroitDecision(ApprovalStep step, Long idUtilisateur, String roleUtilisateur, Long idCreateur) {
        if (idUtilisateur != null && idUtilisateur.equals(idCreateur)) {
            throw new IllegalStateException("Le créateur d'un document ne peut jamais l'approuver.");
        }
        if (roleUtilisateur == null
                || !(roleUtilisateur.equals(step.getRoleRequis()) || "ADMIN".equals(roleUtilisateur))) {
            throw new IllegalStateException("Cette étape (niveau " + step.getLevel() + ") doit être validée par le rôle "
                    + step.getRoleRequis() + ".");
        }
    }

    public List<ApprovalStep> getEtapesCourantesPourRole(String typeDocument, String role) {
        if (role == null) return List.of();
        java.util.Collection<String> roles = "ADMIN".equals(role)
                ? regleRepo.findAll().stream().map(RegleApprobation::getRoleRequis).distinct().toList()
                : List.of(role);
        if (roles.isEmpty()) return List.of();
        return approvalStepRepo.findEtapesCourantesPourRoles(typeDocument, roles);
    }

    public List<ApprovalStep> getEtapesDocument(String typeDocument, Long documentId) {
        return approvalStepRepo.findByDocumentTypeAndDocumentIdOrderByLevel(typeDocument, documentId);
    }

    public List<ApprovalStep> getEtapesEnAttente(String typeDocument, Long documentId) {
        return approvalStepRepo.findPendingSteps(typeDocument, documentId);
    }

    public boolean estApprouve(String typeDocument, Long documentId) {
        List<ApprovalStep> etapes = getEtapesDocument(typeDocument, documentId);
        if (etapes.isEmpty()) return false;
        
        return etapes.stream().allMatch(e -> e.getDecision() == ApprovalStep.Decision.APPROUVE);
    }

    public boolean estRejete(String typeDocument, Long documentId) {
        List<ApprovalStep> etapes = getEtapesDocument(typeDocument, documentId);
        if (etapes.isEmpty()) return false;
        
        return etapes.stream().anyMatch(e -> e.getDecision() == ApprovalStep.Decision.REJETE);
    }

    public ApprovalStep getEtapeCourante(String typeDocument, Long documentId) {
        List<ApprovalStep> enAttente = getEtapesEnAttente(typeDocument, documentId);
        return enAttente.isEmpty() ? null : enAttente.get(0);
    }

    @Transactional
    public void reinitialiserWorkflow(String typeDocument, Long documentId) {
        List<ApprovalStep> etapes = getEtapesDocument(typeDocument, documentId);
        approvalStepRepo.deleteAll(etapes);
    }
}
