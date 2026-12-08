package mg.itu.rh.recrutement.service;

import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.recrutement.model.Candidature;
import mg.itu.rh.recrutement.model.Entretien;
import mg.itu.rh.recrutement.model.Evaluation;
import mg.itu.rh.recrutement.model.Evaluateur;
import mg.itu.rh.recrutement.model.StatutCandidature;
import mg.itu.rh.recrutement.model.StatutEntretien;
import mg.itu.rh.recrutement.repository.CandidatureRepository;
import mg.itu.rh.recrutement.repository.EntretienRepository;
import mg.itu.rh.recrutement.repository.EvaluationRepository;
import mg.itu.rh.recrutement.repository.EvaluateurRepository;
import mg.itu.rh.socle.JournalService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EntretienServiceTest {

    @Mock
    private CandidatureRepository candidatureRepo;

    @Mock
    private EntretienRepository entretienRepo;

    @Mock
    private EvaluateurRepository evaluateurRepo;

    @Mock
    private EvaluationRepository evaluationRepo;

    @Mock
    private AccessGuard accessGuard;

    @Mock
    private JournalService journal;

    private EntretienService entretienService;
    private EvaluationService evaluationService;

    @BeforeEach
    void setUp() {
        entretienService = new EntretienService(candidatureRepo, entretienRepo, accessGuard, journal);
        evaluationService = new EvaluationService(entretienRepo, evaluateurRepo, evaluationRepo, accessGuard, journal);
    }

    @Test
    void planifier_refuse_une_candidature_deja_cloturee() {
        Candidature candidature = new Candidature();
        candidature.setId(5L);
        candidature.setStatut(StatutCandidature.CLOTUREE);

        when(candidatureRepo.findById(5L)).thenReturn(Optional.of(candidature));

        assertThrows(RegleMetierException.class,
                () -> entretienService.planifier(5L, LocalDate.now().plusDays(2), "Salle A"));
    }

    @Test
    void evaluer_refuse_une_note_en_dehors_de_la_plage() {
        assertThrows(RegleMetierException.class,
                () -> evaluationService.noter(10L, 3L, new BigDecimal("21.00"), "Note impossible"));
    }

    @Test
    void evaluer_persiste_une_evaluation_valide() {
        Entretien entretien = new Entretien();
        entretien.setId(12L);
        entretien.setStatut(StatutEntretien.PLANIFIE);

        Evaluateur evaluateur = new Evaluateur();
        evaluateur.setId(3L);

        Evaluation evaluation = new Evaluation();
        evaluation.setId(99L);
        evaluation.setEntretien(entretien);
        evaluation.setEvaluateur(evaluateur);
        evaluation.setNote(new BigDecimal("16.50"));

        when(entretienRepo.findById(12L)).thenReturn(Optional.of(entretien));
        when(evaluateurRepo.findById(3L)).thenReturn(Optional.of(evaluateur));
        when(evaluationRepo.existsByEntretienIdAndEvaluateurId(12L, 3L)).thenReturn(false);
        when(evaluationRepo.save(org.mockito.ArgumentMatchers.any(Evaluation.class))).thenReturn(evaluation);

        Evaluation creee = evaluationService.noter(12L, 3L, new BigDecimal("16.50"), "Bonne impression");

        assertEquals(99L, creee.getId());
        assertEquals(new BigDecimal("16.50"), creee.getNote());
    }
}
