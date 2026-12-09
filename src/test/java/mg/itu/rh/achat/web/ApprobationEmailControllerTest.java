package mg.itu.rh.achat.web;

import mg.itu.rh.achat.service.DemandeAchatV2Service;
import mg.itu.rh.achat.service.JetonApprobationService;
import mg.itu.rh.socle.model.ApprovalStep;
import mg.itu.rh.socle.repository.ApprovalStepRepository;
import mg.itu.rh.socle.repository.UtilisateurRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ui.ExtendedModelMap;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ApprobationEmailControllerTest {

    @Mock private JetonApprobationService jetons;
    @Mock private ApprovalStepRepository stepRepo;
    @Mock private UtilisateurRepository utilisateurRepo;
    @Mock private DemandeAchatV2Service daService;

    @InjectMocks private ApprobationEmailController controller;

    @Test
    void jetonEmailRejoue_refuse() {
        when(jetons.verifier("t")).thenReturn(
                new JetonApprobationService.Jeton(10L, "APPROUVE", 2L, System.currentTimeMillis() + 3_600_000));
        ApprovalStep dejaTraitee = new ApprovalStep();
        dejaTraitee.setId(10L);
        dejaTraitee.setDecision(ApprovalStep.Decision.APPROUVE);
        when(stepRepo.findById(10L)).thenReturn(Optional.of(dejaTraitee));

        ExtendedModelMap model = new ExtendedModelMap();
        controller.ouvrir("t", model);

        assertTrue(String.valueOf(model.get("erreur")).contains("déjà été utilisé"));
        verify(daService, never()).approuver(anyLong(), anyLong(), anyString(), anyString());
    }
}
