package mg.itu.rh.achat.service;

import mg.itu.rh.achat.model.DemandeAchat;
import mg.itu.rh.achat.model.LigneDemandeAchat;
import mg.itu.rh.achat.model.StatutDemandeAchat;
import mg.itu.rh.achat.repository.DemandeAchatRepository;
import mg.itu.rh.achat.repository.LigneDemandeAchatRepository;
import mg.itu.rh.contrat.model.Employe;
import mg.itu.rh.socle.service.SequenceNumerotationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DemandeAchatServiceTest {

    @Mock
    private DemandeAchatRepository repository;

    @Mock
    private LigneDemandeAchatRepository ligneRepository;

    @Mock
    private SequenceNumerotationService sequenceService;

    @InjectMocks
    private DemandeAchatService service;

    private DemandeAchat demande;
    private LigneDemandeAchat ligne;

    @BeforeEach
    void setUp() {
        demande = new DemandeAchat();
        demande.setId(1L);
        demande.setReference("DA-001");
        demande.setStatut(StatutDemandeAchat.BROUILLON);
        demande.setDateBesoin(LocalDate.now());

        ligne = new LigneDemandeAchat();
        ligne.setId(1L);
        ligne.setDesignation("Ordinateur");
        ligne.setQuantite(2);
        ligne.setPrixUnitaireEstime(new BigDecimal("1500000"));
    }

    @Test
    void testCreerDemande() {
        when(sequenceService.genererNumero("DA")).thenReturn("DA-001");
        when(repository.save(any(DemandeAchat.class))).thenReturn(demande);
        when(ligneRepository.save(any(LigneDemandeAchat.class))).thenReturn(ligne);

        DemandeAchat result = service.creerDemande(demande, Arrays.asList(ligne));

        assertNotNull(result);
        assertEquals("DA-001", result.getReference());
        assertEquals(StatutDemandeAchat.BROUILLON, result.getStatut());
        verify(repository, times(2)).save(any(DemandeAchat.class));
        verify(ligneRepository, times(1)).save(any(LigneDemandeAchat.class));
    }

    @Test
    void testSoumettrePourValidation() {
        when(repository.findById(1L)).thenReturn(Optional.of(demande));
        when(repository.save(any(DemandeAchat.class))).thenReturn(demande);

        DemandeAchat result = service.soumettrePourValidation(1L);

        assertNotNull(result);
        assertEquals(StatutDemandeAchat.SOUMISE, result.getStatut());
        assertNotNull(result.getDateSoumission());
        verify(repository, times(1)).save(any(DemandeAchat.class));
    }

    @Test
    void testSoumettrePourValidation_EtatNonValide() {
        demande.setStatut(StatutDemandeAchat.SOUMISE);
        when(repository.findById(1L)).thenReturn(Optional.of(demande));

        assertThrows(IllegalStateException.class, () -> service.soumettrePourValidation(1L));
        verify(repository, never()).save(any(DemandeAchat.class));
    }

    @Test
    void testValiderEtape() {
        demande.setStatut(StatutDemandeAchat.SOUMISE);
        when(repository.findById(1L)).thenReturn(Optional.of(demande));
        when(repository.save(any(DemandeAchat.class))).thenReturn(demande);

        DemandeAchat result = service.validerEtape(1L, StatutDemandeAchat.VALIDEE_CHEF);

        assertNotNull(result);
        assertEquals(StatutDemandeAchat.VALIDEE_CHEF, result.getStatut());
        verify(repository, times(1)).save(any(DemandeAchat.class));
    }

    @Test
    void testValiderEtape_TransitionNonValide() {
        demande.setStatut(StatutDemandeAchat.BROUILLON);
        when(repository.findById(1L)).thenReturn(Optional.of(demande));

        assertThrows(IllegalStateException.class, () -> service.validerEtape(1L, StatutDemandeAchat.VALIDEE_CHEF));
        verify(repository, never()).save(any(DemandeAchat.class));
    }

    @Test
    void testRejeter() {
        demande.setStatut(StatutDemandeAchat.SOUMISE);
        when(repository.findById(1L)).thenReturn(Optional.of(demande));
        when(repository.save(any(DemandeAchat.class))).thenReturn(demande);

        DemandeAchat result = service.rejeter(1L);

        assertNotNull(result);
        assertEquals(StatutDemandeAchat.REJETEE, result.getStatut());
        verify(repository, times(1)).save(any(DemandeAchat.class));
    }

    @Test
    void testRejeter_EtatNonValide() {
        demande.setStatut(StatutDemandeAchat.BROUILLON);
        when(repository.findById(1L)).thenReturn(Optional.of(demande));

        assertThrows(IllegalStateException.class, () -> service.rejeter(1L));
        verify(repository, never()).save(any(DemandeAchat.class));
    }

    @Test
    void testAnnuler() {
        when(repository.findById(1L)).thenReturn(Optional.of(demande));
        when(repository.save(any(DemandeAchat.class))).thenReturn(demande);

        DemandeAchat result = service.annuler(1L);

        assertNotNull(result);
        assertEquals(StatutDemandeAchat.ANNULEE, result.getStatut());
        verify(repository, times(1)).save(any(DemandeAchat.class));
    }

    @Test
    void testConvertirEnBC() {
        demande.setStatut(StatutDemandeAchat.VALIDEE_DG);
        when(repository.findById(1L)).thenReturn(Optional.of(demande));
        when(repository.save(any(DemandeAchat.class))).thenReturn(demande);

        DemandeAchat result = service.convertirEnBC(1L);

        assertNotNull(result);
        assertEquals(StatutDemandeAchat.CONVERTIE_EN_BC, result.getStatut());
        verify(repository, times(1)).save(any(DemandeAchat.class));
    }

    @Test
    void testConvertirEnBC_EtatNonValide() {
        demande.setStatut(StatutDemandeAchat.SOUMISE);
        when(repository.findById(1L)).thenReturn(Optional.of(demande));

        assertThrows(IllegalStateException.class, () -> service.convertirEnBC(1L));
        verify(repository, never()).save(any(DemandeAchat.class));
    }

    @Test
    void testFindById() {
        when(repository.findById(1L)).thenReturn(Optional.of(demande));

        DemandeAchat result = service.findById(1L);

        assertNotNull(result);
        assertEquals(demande, result);
        verify(repository, times(1)).findById(1L);
    }

    @Test
    void testFindAll() {
        when(repository.findAll()).thenReturn(Arrays.asList(demande));

        List<DemandeAchat> result = service.findAll();

        assertNotNull(result);
        assertEquals(1, result.size());
        verify(repository, times(1)).findAll();
    }

    @Test
    void testFindByStatut() {
        when(repository.findByStatut(StatutDemandeAchat.BROUILLON)).thenReturn(Arrays.asList(demande));

        List<DemandeAchat> result = service.findByStatut(StatutDemandeAchat.BROUILLON);

        assertNotNull(result);
        assertEquals(1, result.size());
        verify(repository, times(1)).findByStatut(StatutDemandeAchat.BROUILLON);
    }
}
