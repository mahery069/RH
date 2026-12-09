package mg.itu.rh.achat.service;

import mg.itu.rh.achat.model.DemandeAchatV2;
import mg.itu.rh.achat.model.LigneDemandeAchatV2;
import mg.itu.rh.achat.port.DispatchService;
import mg.itu.rh.achat.port.StockQueryPort;
import mg.itu.rh.achat.repository.DemandeAchatV2Repository;
import mg.itu.rh.achat.repository.LigneDemandeAchatV2Repository;
import mg.itu.rh.socle.UtilisateurCourant;
import mg.itu.rh.socle.model.ApprovalStep;
import mg.itu.rh.socle.port.BudgetPort;
import mg.itu.rh.socle.service.ApprobationService;
import mg.itu.rh.socle.service.NumerotationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DemandeAchatV2ServiceTest {

    @Mock private DemandeAchatV2Repository daRepo;
    @Mock private LigneDemandeAchatV2Repository ligneRepo;
    @Mock private NumerotationService numerotationService;
    @Mock private ApprobationService approbationService;
    @Mock private BudgetPort budgetPort;
    @Mock private UtilisateurCourant courant;
    @Mock private StockQueryPort stockQuery;
    @Mock private DispatchService dispatchService;
    @Mock private mg.itu.rh.socle.repository.UtilisateurRepository utilisateurRepo;
    @Mock private mg.itu.rh.contrat.repository.EmployeRepository employeRepo;
    @Mock private mg.itu.rh.conge.port.AbsencePort absencePort;

    @InjectMocks
    private DemandeAchatV2Service service;

    private DemandeAchatV2 da;
    private LigneDemandeAchatV2 ligne;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "courant", courant);
        ReflectionTestUtils.setField(service, "stockQuery", stockQuery);
        ReflectionTestUtils.setField(service, "dispatchService", dispatchService);
        connecte(1L, "EMPLOYE");

        da = new DemandeAchatV2();
        da.setId(1L);
        da.setReference("DA-2026-0001");
        da.setIdDemandeur(1L);
        da.setIdCentreCout(1L);
        da.setNature(DemandeAchatV2.Nature.NON_MATIERE_PREMIERE);
        da.setJustification("Besoin urgent");
        da.setDateSouhaitee(LocalDate.now().plusDays(10));
        da.setStatut(DemandeAchatV2.Statut.BROUILLON);

        ligne = new LigneDemandeAchatV2();
        ligne.setId(1L);
        ligne.setDescriptionLibre("Ordinateur");
        ligne.setQuantite(BigDecimal.valueOf(2));
        ligne.setPrixEstime(BigDecimal.valueOf(1500000));

        when(daRepo.findById(1L)).thenReturn(Optional.of(da));
        when(daRepo.save(any(DemandeAchatV2.class))).thenAnswer(i -> i.getArgument(0));
    }

    private void connecte(Long id, String role) {
        when(courant.getId()).thenReturn(id);
        when(courant.getRole()).thenReturn(role);
    }

    private ApprovalStep etape(String role) {
        ApprovalStep s = new ApprovalStep();
        s.setId(10L);
        s.setLevel(1);
        s.setRoleRequis(role);
        s.setDecision(ApprovalStep.Decision.EN_ATTENTE);
        return s;
    }

    @Test
    void creer_calculeMontantEtReference() {
        when(numerotationService.genererNumero("DA")).thenReturn("DA-2026-0001");
        DemandeAchatV2 nouvelle = new DemandeAchatV2();
        nouvelle.setIdCentreCout(1L);
        nouvelle.setNature(DemandeAchatV2.Nature.NON_MATIERE_PREMIERE);
        nouvelle.setJustification("Renouvellement");
        nouvelle.setDateSouhaitee(LocalDate.now().plusDays(3));

        DemandeAchatV2 result = service.creer(nouvelle, List.of(ligne));

        assertEquals("DA-2026-0001", result.getReference());
        assertEquals(0, new BigDecimal("3000000").compareTo(result.getMontantEstime()));
        assertEquals(DemandeAchatV2.Statut.BROUILLON, result.getStatut());
        assertEquals(1L, result.getIdDemandeur());
        assertEquals(1, result.getLignes().size());
    }

    @Test
    void creer_reglesDeSaisie() {
        assertThrows(IllegalArgumentException.class, () -> service.creer(da, List.of()));
        ligne.setQuantite(BigDecimal.ZERO);
        assertThrows(IllegalArgumentException.class, () -> service.creer(da, List.of(ligne)));
        ligne.setQuantite(BigDecimal.ONE);
        da.setDateSouhaitee(LocalDate.now().minusDays(1));
        assertThrows(IllegalArgumentException.class, () -> service.creer(da, List.of(ligne)));
        da.setDateSouhaitee(LocalDate.now().plusDays(1));
        da.setJustification(" ");
        assertThrows(IllegalArgumentException.class, () -> service.creer(da, List.of(ligne)));
        da.setJustification("ok");
        da.setIdCentreCout(null);
        assertThrows(IllegalArgumentException.class, () -> service.creer(da, List.of(ligne)));
    }

    @Test
    void matierePremiere_parUnDemandeurInformatique_refusee() {
        da.setNature(DemandeAchatV2.Nature.MATIERE_PREMIERE);
        assertThrows(IllegalStateException.class, () -> service.creer(da, List.of(ligne)));
    }

    @Test
    void matierePremiere_parProduction_acceptee() {
        connecte(2L, "PRODUCTION");
        when(numerotationService.genererNumero("DA")).thenReturn("DA-2026-0002");
        da.setNature(DemandeAchatV2.Nature.MATIERE_PREMIERE);
        da.setIdDemandeur(null);
        assertNotNull(service.creer(da, List.of(ligne)));
    }

    @Test
    void soumettre_initialiseLeCircuit() {
        da.getLignes().add(ligne);
        da.setMontantEstime(BigDecimal.valueOf(3000000));
        when(budgetPort.verifierDisponibilite(any(), any(), any())).thenReturn(true);
        when(approbationService.initialiserWorkflow(eq("DA"), eq(1L), any())).thenReturn(List.of(etape("MANAGER")));

        DemandeAchatV2 result = service.soumettre(1L);

        assertEquals(DemandeAchatV2.Statut.SOUMISE, result.getStatut());
        verify(approbationService).initialiserWorkflow(eq("DA"), eq(1L), any());
    }

    @Test
    void soumettre_budgetInsuffisant() {
        da.getLignes().add(ligne);
        da.setMontantEstime(BigDecimal.valueOf(3000000));
        when(budgetPort.verifierDisponibilite(any(), any(), any())).thenReturn(false);
        assertThrows(IllegalStateException.class, () -> service.soumettre(1L));
    }

    @Test
    void approbationParLeCreateur_refusee() {
        da.setStatut(DemandeAchatV2.Statut.SOUMISE);
        da.setIdDemandeur(100L);
        when(approbationService.getEtapeCourante("DA", 1L)).thenReturn(etape("MANAGER"));

        assertThrows(IllegalStateException.class, () -> service.approuver(1L, 100L, "MANAGER", "OK"));
        verify(approbationService, never()).approuver(anyLong(), any(), any());
    }

    @Test
    void approbation_derniereEtape_daApprouveeEtBudgetEngage() {
        da.setStatut(DemandeAchatV2.Statut.SOUMISE);
        da.setMontantEstime(new BigDecimal("50000"));
        when(approbationService.getEtapeCourante("DA", 1L)).thenReturn(etape("MANAGER"));
        when(approbationService.estApprouve("DA", 1L)).thenReturn(true);

        DemandeAchatV2 result = service.approuver(1L, 5L, "MANAGER", "OK");

        assertEquals(DemandeAchatV2.Statut.APPROUVEE, result.getStatut());
        verify(budgetPort).reserverBudget(eq(1L), anyInt(), eq(new BigDecimal("50000")));
    }

    @Test
    void rejetSansMotif_refuse() {
        da.setStatut(DemandeAchatV2.Statut.SOUMISE);
        assertThrows(IllegalArgumentException.class, () -> service.rejeter(1L, 100L, "MANAGER", null));
    }

    @Test
    void renvoi_remetEnBrouillon() {
        connecte(5L, "MANAGER");
        da.setStatut(DemandeAchatV2.Statut.SOUMISE);
        when(approbationService.getEtapeCourante("DA", 1L)).thenReturn(etape("MANAGER"));

        assertEquals(DemandeAchatV2.Statut.BROUILLON, service.renvoyer(1L, "Préciser le modèle").getStatut());
    }

    @Test
    void stockSuffisant_daServieParStockSansConsultation() {
        connecte(3L, "ACHETEUR");
        da.setStatut(DemandeAchatV2.Statut.APPROUVEE);
        ligne.setIdArticle(7L);
        da.getLignes().add(ligne);
        when(stockQuery.disponible(7L, null)).thenReturn(BigDecimal.TEN);

        DemandeAchatV2 result = service.dispatchStock(1L);

        assertEquals(DemandeAchatV2.Statut.SERVIE_PAR_STOCK, result.getStatut());
        verify(dispatchService).dispatcher(1L, Map.of(7L, BigDecimal.valueOf(2)));
    }

    @Test
    void dispatchPartiel_6enStock_4aAcheter() {
        connecte(3L, "ACHETEUR");
        da.setStatut(DemandeAchatV2.Statut.APPROUVEE);
        ligne.setIdArticle(7L);
        ligne.setQuantite(BigDecimal.TEN);
        da.getLignes().add(ligne);
        when(stockQuery.disponible(7L, null)).thenReturn(BigDecimal.valueOf(6));

        DemandeAchatV2 result = service.dispatchStock(1L);

        assertEquals(DemandeAchatV2.Statut.EN_CONSULTATION, result.getStatut());
        assertEquals(0, BigDecimal.valueOf(6).compareTo(ligne.getQteDispatchee()));
        assertEquals(0, BigDecimal.valueOf(4).compareTo(ligne.getQteAcheter()));
    }

    @Test
    void annuler_apresApprobation_libereLeBudget() {
        da.setStatut(DemandeAchatV2.Statut.APPROUVEE);
        da.setMontantEstime(new BigDecimal("1000"));

        assertEquals(DemandeAchatV2.Statut.ANNULEE, service.annuler(1L).getStatut());
        verify(budgetPort).libererReservation(eq(1L), anyInt(), eq(new BigDecimal("1000")));
    }

    @Test
    void annuler_dejaCommandee_refuse() {
        da.setStatut(DemandeAchatV2.Statut.COMMANDEE);
        assertThrows(IllegalStateException.class, () -> service.annuler(1L));
    }

    /** Hierarchie : demandeur (user 1, employe 11) -> chef (user 2, employe 12) -> N+2 (user 3, employe 13). */
    private void hierarchie() {
        ReflectionTestUtils.setField(service, "utilisateurRepo", utilisateurRepo);
        ReflectionTestUtils.setField(service, "employeRepo", employeRepo);
        ReflectionTestUtils.setField(service, "absencePort", absencePort);
        long[][] liens = {{1, 11, 12}, {2, 12, 13}, {3, 13, 0}};
        for (long[] l : liens) {
            mg.itu.rh.socle.model.Utilisateur u = new mg.itu.rh.socle.model.Utilisateur();
            u.setId(l[0]);
            u.setIdEmploye(l[1]);
            mg.itu.rh.contrat.model.Employe e = new mg.itu.rh.contrat.model.Employe();
            e.setId(l[1]);
            e.setManagerEmployeId(l[2] == 0 ? null : l[2]);
            when(utilisateurRepo.findById(l[0])).thenReturn(Optional.of(u));
            when(utilisateurRepo.findByIdEmploye(l[1])).thenReturn(Optional.of(u));
            when(employeRepo.findById(l[1])).thenReturn(Optional.of(e));
        }
        da.setStatut(DemandeAchatV2.Statut.SOUMISE);
        when(approbationService.getEtapeCourante("DA", 1L)).thenReturn(etape("MANAGER"));
    }

    @Test
    void chefHierarchique_trouveViaManagerDeLEmploye() {
        hierarchie();
        assertEquals(2L, service.chefEffectif(da).idUtilisateur());
        assertFalse(service.chefEffectif(da).delegue());
        assertDoesNotThrow(() -> service.approuver(1L, 2L, "MANAGER", "OK"));
        assertThrows(IllegalStateException.class, () -> service.approuver(1L, 3L, "MANAGER", "OK"));
    }

    @Test
    void approbateurEnConge_delegationAuSuperieur() {
        hierarchie();
        when(absencePort.estAbsent(eq(12L), any())).thenReturn(true);

        assertEquals(3L, service.chefEffectif(da).idUtilisateur());
        assertTrue(service.chefEffectif(da).delegue());
        assertThrows(IllegalStateException.class, () -> service.approuver(1L, 2L, "MANAGER", "OK"));
        assertDoesNotThrow(() -> service.approuver(1L, 3L, "MANAGER", "OK"));
    }
}
