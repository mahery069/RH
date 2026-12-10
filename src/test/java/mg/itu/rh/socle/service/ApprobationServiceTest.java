package mg.itu.rh.socle.service;

import mg.itu.rh.socle.model.ApprovalStep;
import mg.itu.rh.socle.model.RegleApprobation;
import mg.itu.rh.socle.repository.ApprovalStepRepository;
import mg.itu.rh.socle.repository.RegleApprobationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ApprobationServiceTest {

    @Mock
    private ApprovalStepRepository approvalStepRepo;

    @Mock
    private RegleApprobationRepository regleRepo;

    @InjectMocks
    private ApprobationService service;

    @Test
    void testInitialiserWorkflow_AvecRegles() {
        RegleApprobation regle1 = new RegleApprobation();
        regle1.setTypeDocument("DA");
        regle1.setNiveau(1);
        regle1.setRoleRequis("CHEF_DEPARTEMENT");

        when(regleRepo.findByTypeDocumentAndMontant(eq("DA"), any(BigDecimal.class)))
                .thenReturn(List.of(regle1));
        when(approvalStepRepo.save(any(ApprovalStep.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(approvalStepRepo.findByDocumentTypeAndDocumentIdOrderByLevel("DA", 1L))
                .thenAnswer(invocation -> {
                    ApprovalStep step = new ApprovalStep();
                    step.setLevel(1);
                    step.setRoleRequis("CHEF_DEPARTEMENT");
                    step.setDecision(ApprovalStep.Decision.EN_ATTENTE);
                    return List.of(step);
                });

        List<ApprovalStep> etapes = service.initialiserWorkflow("DA", 1L, BigDecimal.valueOf(50000));

        assertNotNull(etapes);
        assertEquals(1, etapes.size());
        assertEquals("CHEF_DEPARTEMENT", etapes.get(0).getRoleRequis());
        assertEquals(ApprovalStep.Decision.EN_ATTENTE, etapes.get(0).getDecision());
    }

    @Test
    void testApprouver() {
        ApprovalStep step = new ApprovalStep();
        step.setId(1L);
        step.setDecision(ApprovalStep.Decision.EN_ATTENTE);

        when(approvalStepRepo.findById(1L)).thenReturn(Optional.of(step));
        when(approvalStepRepo.save(any(ApprovalStep.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ApprovalStep result = service.approuver(1L, 100L, "OK");

        assertNotNull(result);
        assertEquals(ApprovalStep.Decision.APPROUVE, result.getDecision());
        assertEquals(100L, result.getApproverId());
        assertEquals("OK", result.getCommentaire());
        assertNotNull(result.getDecidedAt());
    }

    @Test
    void testApprouver_EtapeDejaTraitee() {
        ApprovalStep step = new ApprovalStep();
        step.setId(1L);
        step.setDecision(ApprovalStep.Decision.APPROUVE);

        when(approvalStepRepo.findById(1L)).thenReturn(Optional.of(step));

        assertThrows(IllegalStateException.class, () -> service.approuver(1L, 100L, "OK"));
    }

    @Test
    void testRejeter_SansMotif() {
        ApprovalStep step = new ApprovalStep();
        step.setId(1L);
        step.setDecision(ApprovalStep.Decision.EN_ATTENTE);

        when(approvalStepRepo.findById(1L)).thenReturn(Optional.of(step));

        assertThrows(IllegalArgumentException.class, () -> service.rejeter(1L, 100L, null));
    }

    @Test
    void testRejeter_AvecMotif() {
        ApprovalStep step = new ApprovalStep();
        step.setId(1L);
        step.setDecision(ApprovalStep.Decision.EN_ATTENTE);

        when(approvalStepRepo.findById(1L)).thenReturn(Optional.of(step));
        when(approvalStepRepo.save(any(ApprovalStep.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ApprovalStep result = service.rejeter(1L, 100L, "Non conforme");

        assertNotNull(result);
        assertEquals(ApprovalStep.Decision.REJETE, result.getDecision());
        assertEquals("Non conforme", result.getCommentaire());
    }

    @Test
    void testEstApprouve() {
        when(approvalStepRepo.findByDocumentTypeAndDocumentIdOrderByLevel("DA", 1L))
                .thenReturn(List.of());

        boolean result = service.estApprouve("DA", 1L);

        assertFalse(result);
    }

    private RegleApprobation regle(int niveau, String role) {
        RegleApprobation r = new RegleApprobation();
        r.setTypeDocument("DA");
        r.setNiveau(niveau);
        r.setRoleRequis(role);
        r.setCumulatif(true);
        return r;
    }

    @Test
    void da50000_unSeulNiveau() {
        when(regleRepo.findByTypeDocumentAndMontant("DA", new BigDecimal("50000")))
                .thenReturn(List.of(regle(1, "MANAGER")));
        service.initialiserWorkflow("DA", 1L, new BigDecimal("50000"));
        verify(approvalStepRepo, times(1)).save(any(ApprovalStep.class));
    }

    @Test
    void da2M_troisNiveauxCumulatifs() {
        when(regleRepo.findByTypeDocumentAndMontant("DA", new BigDecimal("2000000")))
                .thenReturn(List.of(regle(1, "MANAGER"), regle(2, "DIRECTEUR_FINANCIER"), regle(3, "DIRECTION_GENERALE")));
        service.initialiserWorkflow("DA", 1L, new BigDecimal("2000000"));
        org.mockito.ArgumentCaptor<ApprovalStep> c = org.mockito.ArgumentCaptor.forClass(ApprovalStep.class);
        verify(approvalStepRepo, times(3)).save(c.capture());
        assertEquals(List.of(1, 2, 3), c.getAllValues().stream().map(ApprovalStep::getLevel).toList());
    }
}
