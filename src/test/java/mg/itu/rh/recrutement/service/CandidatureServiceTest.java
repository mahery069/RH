package mg.itu.rh.recrutement.service;

import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.recrutement.model.Candidat;
import mg.itu.rh.recrutement.model.Candidature;
import mg.itu.rh.recrutement.model.OffreRecrutement;
import mg.itu.rh.recrutement.model.StatutCandidature;
import mg.itu.rh.recrutement.model.StatutOffre;
import mg.itu.rh.recrutement.repository.CandidatRepository;
import mg.itu.rh.recrutement.repository.CandidatureRepository;
import mg.itu.rh.recrutement.repository.EntretienRepository;
import mg.itu.rh.recrutement.repository.EvaluationRepository;
import mg.itu.rh.recrutement.repository.OffreRecrutementRepository;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.NotificationService;
import mg.itu.rh.socle.model.Document;
import mg.itu.rh.socle.model.TypeDocument;
import mg.itu.rh.socle.service.DocumentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CandidatureServiceTest {

    @Mock
    private OffreRecrutementRepository offreRepo;

    @Mock
    private CandidatRepository candidatRepo;

    @Mock
    private CandidatureRepository candidatureRepo;

    @Mock
    private EntretienRepository entretienRepo;

    @Mock
    private EvaluationRepository evaluationRepo;

    @Mock
    private DocumentService documentService;

    @Mock
    private JournalService journal;

    @Mock
    private NotificationService notifications;

    @Mock
    private AccessGuard accessGuard;

    private CandidatureService service;

    @BeforeEach
    void setUp() {
        service = new CandidatureService(offreRepo, candidatRepo, candidatureRepo,
                entretienRepo, evaluationRepo, documentService, journal, notifications, accessGuard);
    }

    @Test
    void creer_refuse_une_candidature_sur_offre_non_publique() {
        OffreRecrutement offre = new OffreRecrutement();
        offre.setId(10L);
        offre.setStatut(StatutOffre.BROUILLON);

        when(offreRepo.findById(10L)).thenReturn(Optional.of(offre));

        MockMultipartFile cv = new MockMultipartFile("cv", "cv.pdf", "application/pdf", "contenu".getBytes());
        assertThrows(RegleMetierException.class,
                () -> service.creer(10L, "Alice", "Martin", "alice@test.fr", cv));
    }

    @Test
    void creer_refuse_un_profil_doublon_par_email() {
        OffreRecrutement offre = new OffreRecrutement();
        offre.setId(11L);
        offre.setStatut(StatutOffre.PUBLIEE);
        offre.setDatePublication(java.time.LocalDate.now());

        Candidat candidat = new Candidat();
        candidat.setId(7L);
        candidat.setEmail("alice@test.fr");

        when(offreRepo.findById(11L)).thenReturn(Optional.of(offre));
        when(candidatRepo.findByEmailIgnoreCase("alice@test.fr")).thenReturn(Optional.of(candidat));
        when(candidatureRepo.existsByOffreIdAndCandidatId(11L, 7L)).thenReturn(true);

        MockMultipartFile cv = new MockMultipartFile("cv", "cv.pdf", "application/pdf", "contenu".getBytes());
        assertThrows(RegleMetierException.class,
                () -> service.creer(11L, "Alice", "Martin", "alice@test.fr", cv));
    }

    @Test
    void creer_persiste_une_candidature_valide() {
        OffreRecrutement offre = new OffreRecrutement();
        offre.setId(12L);
        offre.setStatut(StatutOffre.PUBLIEE);
        offre.setDatePublication(java.time.LocalDate.now());

        Candidat candidat = new Candidat();
        candidat.setId(8L);
        candidat.setEmail("bob@test.fr");

        Candidature candidature = new Candidature();
        candidature.setId(99L);
        candidature.setOffre(offre);
        candidature.setCandidat(candidat);
        candidature.setStatut(StatutCandidature.EN_ATTENTE);

        Document document = new Document();
        document.setId(101L);
        document.setTypeDocument(TypeDocument.CV);

        when(offreRepo.findById(12L)).thenReturn(Optional.of(offre));
        when(candidatRepo.findByEmailIgnoreCase("bob@test.fr")).thenReturn(Optional.empty());
        when(candidatRepo.save(org.mockito.ArgumentMatchers.any(Candidat.class))).thenReturn(candidat);
        when(candidatureRepo.existsByOffreIdAndCandidatId(12L, 8L)).thenReturn(false);
        when(candidatureRepo.save(org.mockito.ArgumentMatchers.any(Candidature.class))).thenReturn(candidature);
        when(documentService.deposer(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.eq(TypeDocument.CV), org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyLong()))
                .thenReturn(document);

        Candidature creee = service.creer(12L, "Bob", "Dupont", "bob@test.fr", new MockMultipartFile("cv", "cv.pdf", "application/pdf", "contenu".getBytes()));

        assertEquals(99L, creee.getId());
        assertEquals(StatutCandidature.EN_ATTENTE, creee.getStatut());
    }
}
