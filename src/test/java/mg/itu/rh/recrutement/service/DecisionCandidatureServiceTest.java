package mg.itu.rh.recrutement.service;

import mg.itu.rh.besoin.model.DemandeRecrutement;
import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.recrutement.model.Candidature;
import mg.itu.rh.recrutement.model.Entretien;
import mg.itu.rh.recrutement.model.Evaluation;
import mg.itu.rh.recrutement.model.OffreRecrutement;
import mg.itu.rh.recrutement.model.StatutCandidature;
import mg.itu.rh.recrutement.model.StatutOffre;
import mg.itu.rh.recrutement.repository.CandidatureRepository;
import mg.itu.rh.recrutement.repository.EvaluationRepository;
import mg.itu.rh.recrutement.repository.OffreRecrutementRepository;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DecisionCandidatureServiceTest {

    @Mock
    private CandidatureRepository candidatureRepo;

    @Mock
    private OffreRecrutementRepository offreRepo;

    @Mock
    private EvaluationRepository evaluationRepo;

    @Mock
    private JournalService journal;

    @Mock
    private NotificationService notifications;

    @Mock
    private AccessGuard accessGuard;

    private DecisionCandidatureService service;

    @BeforeEach
    void setUp() {
        service = new DecisionCandidatureService(candidatureRepo, offreRepo, evaluationRepo, journal, notifications, accessGuard);
    }

    @Test
    void retenu_refuse_si_une_candidature_n_a_pas_d_evaluation() {
        Candidature candidature = candidatureSimple();
        candidature.setStatut(StatutCandidature.EN_ATTENTE);

        when(candidatureRepo.findById(10L)).thenReturn(Optional.of(candidature));
        when(evaluationRepo.existsByEntretienCandidatureId(10L)).thenReturn(false);

        RegleMetierException ex = assertThrows(RegleMetierException.class,
                () -> service.decider(10L, "RETENU", null));

        assertTrue(ex.getMessage().toLowerCase().contains("évaluation"));
    }

    @Test
    void second_retention_est_refusee_quand_l_effectif_est_deja_atteint() {
        OffreRecrutement offre = offreSimple();
        Candidature actuelle = candidatureSimple();
        actuelle.setId(10L);
        actuelle.setOffre(offre);
        actuelle.setStatut(StatutCandidature.EN_ATTENTE);

        Candidature dejaRetenue = candidatureSimple();
        dejaRetenue.setId(11L);
        dejaRetenue.setOffre(offre);
        dejaRetenue.setStatut(StatutCandidature.RETENUE);

        when(candidatureRepo.findById(10L)).thenReturn(Optional.of(actuelle));
        when(evaluationRepo.existsByEntretienCandidatureId(10L)).thenReturn(true);
        when(offreRepo.findByIdForUpdate(1L)).thenReturn(Optional.of(offre));
        when(candidatureRepo.countByOffreIdAndStatutIn(org.mockito.ArgumentMatchers.eq(1L), org.mockito.ArgumentMatchers.anySet())).thenReturn(1L);

        RegleMetierException ex = assertThrows(RegleMetierException.class,
                () -> service.decider(10L, "RETENU", null));

        assertTrue(ex.getMessage().toLowerCase().contains("effectif"));
    }

    @Test
    void la_liste_d_attente_ne_change_pas_le_statut_et_conserve_le_motif() {
        Candidature candidature = candidatureSimple();
        candidature.setId(20L);
        candidature.setStatut(StatutCandidature.EN_ATTENTE);

        when(candidatureRepo.findById(20L)).thenReturn(Optional.of(candidature));

        Candidature result = service.decider(20L, "LISTE_ATTENTE", "Rang 2");

        assertEquals(StatutCandidature.LISTE_ATTENTE, result.getStatut());
        assertEquals("Rang 2", result.getMotif());
    }

    private Candidature candidatureSimple() {
        Candidature candidature = new Candidature();
        candidature.setId(10L);
        candidature.setOffre(offreSimple());
        candidature.setStatut(StatutCandidature.EN_ATTENTE);
        candidature.setMotif(null);
        return candidature;
    }

    private OffreRecrutement offreSimple() {
        OffreRecrutement offre = new OffreRecrutement();
        offre.setId(1L);
        offre.setReference("OFF-2026-0001");
        offre.setStatut(StatutOffre.PUBLIEE);
        DemandeRecrutement demande = new DemandeRecrutement();
        demande.setId(7L);
        demande.setEffectifDemande(1);
        offre.setDemande(demande);
        return offre;
    }

    private Evaluation evaluationPour(Candidature candidature) {
        Evaluation evaluation = new Evaluation();
        Entretien entretien = new Entretien();
        entretien.setId(99L);
        entretien.setCandidature(candidature);
        evaluation.setEntretien(entretien);
        return evaluation;
    }
}
