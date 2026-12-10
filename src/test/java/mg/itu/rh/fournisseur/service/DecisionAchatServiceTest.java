package mg.itu.rh.fournisseur.service;

import mg.itu.rh.achat.model.BonCommande;
import mg.itu.rh.achat.service.BonCommandeService;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.fournisseur.model.*;
import mg.itu.rh.fournisseur.port.DemandeAchatQueryPort;
import mg.itu.rh.fournisseur.port.DemandeAchatQueryPort.DaApprouvee;
import mg.itu.rh.fournisseur.repository.*;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.UtilisateurCourant;
import mg.itu.rh.socle.port.BudgetPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DecisionAchatServiceTest {

    @Mock ConsultationRepository consultationRepo;
    @Mock PropositionChoixRepository choixRepo;
    @Mock ProformaRepository proformaRepo;
    @Mock PropositionService propositionService;
    @Mock ProformaService proformaService;
    @Mock BonCommandeService bonCommandeService;
    @Mock DemandeAchatQueryPort daPort;
    @Mock BudgetPort budget;
    @Mock UtilisateurCourant user;
    @Mock JournalService journal;
    @InjectMocks DecisionAchatService service;

    private Consultation consultation;
    private PropositionChoix pc;

    @BeforeEach
    void init() {
        consultation = new Consultation();
        consultation.setId(1L);
        consultation.setIdDa(10L);
        consultation.setStatut(StatutConsultation.OUVERTE);

        Proforma proforma = new Proforma();
        proforma.setId(7L);
        proforma.setConsultation(consultation);
        ProformaLigne l = new ProformaLigne();
        l.setQuantite(BigDecimal.TEN);
        l.setPrixUnitaire(BigDecimal.valueOf(10000));
        l.setTauxTva(BigDecimal.valueOf(20));
        proforma.getLignes().add(l);                 // 100 000 HT, 120 000 TTC

        pc = new PropositionChoix();
        pc.setId(3L);
        pc.setConsultation(consultation);
        pc.setIdProformaPropose(7L);
        pc.setIdProposePar(100L);
        pc.setStatut(StatutProposition.AVIS_FINANCE_DONNE);

        when(user.getRole()).thenReturn("DIRECTION_GENERALE");
        when(user.getId()).thenReturn(200L);
        when(choixRepo.findById(3L)).thenReturn(Optional.of(pc));
        when(choixRepo.save(any())).thenAnswer(i -> i.getArgument(0));
        when(proformaRepo.findById(7L)).thenReturn(Optional.of(proforma));
        when(daPort.trouverApprouvee(10L)).thenReturn(Optional.of(new DaApprouvee(10L, "DA-1", 5L, List.of())));
        BonCommande bc = new BonCommande();
        bc.setId(50L);
        when(bonCommandeService.creerDepuisProforma(7L)).thenReturn(bc);
    }

    @Test
    void dgSansAvisFinance_refuse() {
        pc.setStatut(StatutProposition.PROPOSEE);
        assertThrows(RegleMetierException.class,
                () -> service.decider(3L, DecisionDg.APPROUVER, null, null));
    }

    @Test
    void roleNonDg_refuse() {
        when(user.getRole()).thenReturn("ACHETEUR");
        assertThrows(RegleMetierException.class,
                () -> service.decider(3L, DecisionDg.APPROUVER, null, null));
    }

    @Test
    void budgetSuffisant_approuve_reserveEtCreeLeBc() {
        when(budget.verifierDisponibilite(eq(5L), anyInt(), any())).thenReturn(true);
        var r = service.decider(3L, DecisionDg.APPROUVER, null, null);
        assertEquals(50L, r.idBonCommande());
        assertEquals(StatutConsultation.ATTRIBUEE, consultation.getStatut());
        verify(budget).reserverBudget(eq(5L), anyInt(), any());
    }

    @Test
    void budgetInsuffisant_sansUrgence_refuse() {
        when(budget.verifierDisponibilite(eq(5L), anyInt(), any())).thenReturn(false);
        assertThrows(RegleMetierException.class,
                () -> service.decider(3L, DecisionDg.APPROUVER, null, null));
        verify(bonCommandeService, never()).creerDepuisProforma(any());
    }

    @Test
    void budgetInsuffisant_urgent_forceAvecTrace() {
        when(budget.verifierDisponibilite(eq(5L), anyInt(), any())).thenReturn(false);
        var r = service.decider(3L, DecisionDg.URGENT, null, "Rupture imminente de farine");
        assertEquals(50L, r.idBonCommande());
        assertTrue(pc.isUrgenceDg());
        verify(journal).enregistrer(eq("PROPOSITION"), eq(3L), eq("FORCE_PAR_DG"), any(), any(), any());
        verify(budget, never()).reserverBudget(any(), anyInt(), any());
    }

    @Test
    void urgentSansMotif_refuse() {
        when(budget.verifierDisponibilite(eq(5L), anyInt(), any())).thenReturn(false);
        assertThrows(RegleMetierException.class,
                () -> service.decider(3L, DecisionDg.URGENT, null, " "));
    }

    @Test
    void pasMaintenant_mettLaConsultationEnAttente() {
        var r = service.decider(3L, DecisionDg.PAS_MAINTENANT, null, "Trésorerie tendue ce mois-ci");
        assertNull(r.idBonCommande());
        assertEquals(StatutConsultation.EN_ATTENTE, consultation.getStatut());
        assertEquals(StatutProposition.EN_ATTENTE, pc.getStatut());
        verify(bonCommandeService, never()).creerDepuisProforma(any());
    }
}
