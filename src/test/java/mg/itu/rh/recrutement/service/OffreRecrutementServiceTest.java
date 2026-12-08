package mg.itu.rh.recrutement.service;

import mg.itu.rh.besoin.model.DemandeRecrutement;
import mg.itu.rh.besoin.model.StatutDemande;
import mg.itu.rh.besoin.repository.DemandeRecrutementRepository;
import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.recrutement.model.OffreRecrutement;
import mg.itu.rh.recrutement.repository.OffreRecrutementRepository;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OffreRecrutementServiceTest {

    @Mock
    private OffreRecrutementRepository offreRepo;

    @Mock
    private DemandeRecrutementRepository demandeRepo;

    @Mock
    private JournalService journal;

    @Mock
    private NotificationService notifications;

    @Mock
    private AccessGuard guard;

    private OffreRecrutementService service;

    @BeforeEach
    void setUp() {
        service = new OffreRecrutementService(offreRepo, demandeRepo, journal, notifications, guard);
    }

    @Test
    void creer_refuse_si_la_demande_n_est_pas_lancee() {
        DemandeRecrutement demande = new DemandeRecrutement();
        demande.setId(11L);
        demande.setStatut(StatutDemande.VALIDEE_DIRECTION);

        when(demandeRepo.findById(11L)).thenReturn(Optional.of(demande));

        assertThrows(RegleMetierException.class, () -> service.creer(11L, "Offre test", "Aucune"));
    }

    @Test
    void publier_refuse_si_la_description_est_vide() {
        OffreRecrutement offre = new OffreRecrutement();
        offre.setId(22L);
        offre.setStatut(mg.itu.rh.recrutement.model.StatutOffre.BROUILLON);
        offre.setIntitule("Developpeur Java");
        offre.setDescription("   ");
        offre.setDatePublication(null);
        offre.setDateCloture(null);
        DemandeRecrutement demande = new DemandeRecrutement();
        demande.setId(99L);
        demande.setStatut(StatutDemande.LANCEE);
        offre.setDemande(demande);

        when(offreRepo.findById(22L)).thenReturn(Optional.of(offre));

        assertThrows(RegleMetierException.class,
                () -> service.publier(22L, LocalDate.now(), LocalDate.now().minusDays(1)));
    }

    @Test
    void publier_refuse_si_la_date_de_cloture_est_deja_passee() {
        OffreRecrutement offre = new OffreRecrutement();
        offre.setId(23L);
        offre.setStatut(mg.itu.rh.recrutement.model.StatutOffre.BROUILLON);
        offre.setIntitule("Analyste RH");
        offre.setDescription("Description complete");
        offre.setDatePublication(null);
        offre.setDateCloture(null);
        DemandeRecrutement demande = new DemandeRecrutement();
        demande.setId(100L);
        demande.setStatut(StatutDemande.LANCEE);
        offre.setDemande(demande);

        when(offreRepo.findById(23L)).thenReturn(Optional.of(offre));

        assertThrows(RegleMetierException.class,
                () -> service.publier(23L, LocalDate.now(), LocalDate.now().minusDays(1)));
    }
}
