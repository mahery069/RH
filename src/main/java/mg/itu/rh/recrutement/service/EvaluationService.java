package mg.itu.rh.recrutement.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.recrutement.model.Entretien;
import mg.itu.rh.recrutement.model.Evaluation;
import mg.itu.rh.recrutement.model.Evaluateur;
import mg.itu.rh.recrutement.model.StatutCandidature;
import mg.itu.rh.recrutement.model.StatutEntretien;
import mg.itu.rh.recrutement.repository.EvaluationRepository;
import mg.itu.rh.recrutement.repository.EntretienRepository;
import mg.itu.rh.recrutement.repository.EvaluateurRepository;
import mg.itu.rh.socle.JournalService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
@Transactional
public class EvaluationService {

    private final EntretienRepository entretienRepo;
    private final EvaluateurRepository evaluateurRepo;
    private final EvaluationRepository evaluationRepo;
    private final AccessGuard accessGuard;
    private final JournalService journal;

    public Evaluation noter(Long idEntretien, Long idEvaluateur, BigDecimal note, String commentaire) {
        accessGuard.requireRole("RH", "ADMIN");
        if (idEntretien == null) {
            throw new RegleMetierException("L'entretien est obligatoire");
        }
        if (idEvaluateur == null) {
            throw new RegleMetierException("L'évaluateur est obligatoire");
        }
        if (note == null) {
            throw new RegleMetierException("La note est obligatoire");
        }
        if (note.compareTo(BigDecimal.ZERO) < 0 || note.compareTo(new BigDecimal("20.00")) > 0) {
            throw new RegleMetierException("La note doit être comprise entre 0 et 20");
        }

        Entretien entretien = entretienRepo.findById(idEntretien)
                .orElseThrow(() -> new RegleMetierException("Entretien introuvable : " + idEntretien));

        if (entretien.getStatut() == StatutEntretien.ANNULE) {
            throw new RegleMetierException("Un entretien annulé ne peut pas être évalué");
        }
        if (entretien.getCandidature() != null && (entretien.getCandidature().getStatut() == StatutCandidature.RETENUE
                || entretien.getCandidature().getStatut() == StatutCandidature.PROPOSITION_ENVOYEE
                || entretien.getCandidature().getStatut() == StatutCandidature.ACCEPTEE
                || entretien.getCandidature().getStatut() == StatutCandidature.REFUSEE
                || entretien.getCandidature().getStatut() == StatutCandidature.CLOTUREE
                || entretien.getCandidature().getStatut() == StatutCandidature.ECARTEE)) {
            throw new RegleMetierException("Cette candidature a déjà une décision finale, l'évaluation n'est plus autorisée");
        }

        Evaluateur evaluateur = evaluateurRepo.findById(idEvaluateur)
                .orElseThrow(() -> new RegleMetierException("Evaluateur introuvable : " + idEvaluateur));

        if (evaluationRepo.existsByEntretienIdAndEvaluateurId(idEntretien, idEvaluateur)) {
            throw new RegleMetierException("Cet évaluateur a déjà noté cet entretien");
        }

        Evaluation evaluation = new Evaluation();
        evaluation.setEntretien(entretien);
        evaluation.setEvaluateur(evaluateur);
        evaluation.setNote(note);
        evaluation.setCommentaire(commentaire);
        evaluation = evaluationRepo.save(evaluation);
        if (evaluation == null) {
            evaluation = new Evaluation();
            evaluation.setEntretien(entretien);
            evaluation.setEvaluateur(evaluateur);
            evaluation.setNote(note);
            evaluation.setCommentaire(commentaire);
        }
        journal.enregistrer("EVALUATION", evaluation.getId(), "NOTER", null, evaluation.getNote().toPlainString(),
                commentaire == null ? null : commentaire.trim());
        return evaluation;
    }
}
