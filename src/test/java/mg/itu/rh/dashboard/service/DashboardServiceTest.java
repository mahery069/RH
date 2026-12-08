package mg.itu.rh.dashboard.service;

import mg.itu.rh.besoin.model.DemandeRecrutement;
import mg.itu.rh.besoin.model.StatutDemande;
import mg.itu.rh.besoin.repository.DemandeRecrutementRepository;
import mg.itu.rh.besoin.repository.ValidationRepository;
import mg.itu.rh.contrat.model.Contrat;
import mg.itu.rh.contrat.model.Onboarding;
import mg.itu.rh.contrat.model.StatutContrat;
import mg.itu.rh.contrat.model.StatutOnboarding;
import mg.itu.rh.contrat.repository.ContratRepository;
import mg.itu.rh.contrat.repository.OnboardingRepository;
import mg.itu.rh.dashboard.dto.DashboardMetrics;
import mg.itu.rh.embauche.model.StatutPropositionEnum;
import mg.itu.rh.embauche.repository.PropositionEmbaucheRepository;
import mg.itu.rh.recrutement.model.Candidature;
import mg.itu.rh.socle.ParametreService;
import mg.itu.rh.recrutement.model.OffreRecrutement;
import mg.itu.rh.recrutement.model.StatutCandidature;
import mg.itu.rh.recrutement.model.StatutOffre;
import mg.itu.rh.recrutement.repository.CandidatureRepository;
import mg.itu.rh.recrutement.repository.OffreRecrutementRepository;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DashboardServiceTest {

    @Test
    void calculeLesIndicateursPrincipaux() {
        DemandeRecrutementRepository demandeRepo = Mockito.mock(DemandeRecrutementRepository.class);
        OffreRecrutementRepository offreRepo = Mockito.mock(OffreRecrutementRepository.class);
        CandidatureRepository candidatureRepo = Mockito.mock(CandidatureRepository.class);
        ContratRepository contratRepo = Mockito.mock(ContratRepository.class);
        OnboardingRepository onboardingRepo = Mockito.mock(OnboardingRepository.class);
        ValidationRepository validationRepo = Mockito.mock(ValidationRepository.class);
        PropositionEmbaucheRepository propositionEmbaucheRepo = Mockito.mock(PropositionEmbaucheRepository.class);
        ParametreService parametreService = Mockito.mock(ParametreService.class);

        DemandeRecrutement soumise = new DemandeRecrutement();
        soumise.setStatut(StatutDemande.SOUMISE);
        soumise.setDateCreation(LocalDateTime.now().minusDays(2));
        DemandeRecrutement valideeRh = new DemandeRecrutement();
        valideeRh.setStatut(StatutDemande.VALIDEE_RH);
        valideeRh.setDateCreation(LocalDateTime.now().minusDays(4));
        DemandeRecrutement lancee = new DemandeRecrutement();
        lancee.setStatut(StatutDemande.LANCEE);
        lancee.setDateCreation(LocalDateTime.now().minusDays(6));

        Mockito.when(demandeRepo.findAll()).thenReturn(List.of(soumise, valideeRh, lancee));

        OffreRecrutement publiee = new OffreRecrutement();
        publiee.setStatut(StatutOffre.PUBLIEE);
        publiee.setDatePublication(LocalDate.now().minusDays(2));
        publiee.setDateCloture(LocalDate.now().plusDays(30));

        OffreRecrutement brouillon = new OffreRecrutement();
        brouillon.setStatut(StatutOffre.BROUILLON);

        Mockito.when(offreRepo.findByStatut(StatutOffre.PUBLIEE)).thenReturn(List.of(publiee));

        Candidature enAttente = new Candidature();
        enAttente.setStatut(StatutCandidature.EN_ATTENTE);
        Candidature retenue = new Candidature();
        retenue.setStatut(StatutCandidature.RETENUE);
        Candidature acceptee = new Candidature();
        acceptee.setStatut(StatutCandidature.ACCEPTEE);

        Mockito.when(candidatureRepo.findAll()).thenReturn(List.of(enAttente, retenue, acceptee));

        Contrat contratExpirant = new Contrat();
        contratExpirant.setStatut(StatutContrat.SIGNE);
        contratExpirant.setDateFin(LocalDate.now().plusDays(10));

        Mockito.when(parametreService.getIntObligatoireAvecFallback(30,
                "ALERTE_FIN_CONTRAT_JOURS_30", "DELAI_ALERTE_FIN_CONTRAT_JOURS")).thenReturn(30);
        Mockito.when(contratRepo.findByStatutAndDateFinBetween(StatutContrat.SIGNE, LocalDate.now(),
                LocalDate.now().plusDays(30)))
                .thenReturn(List.of(contratExpirant));

        Onboarding enCours = new Onboarding();
        enCours.setStatut(StatutOnboarding.EN_COURS);
        Mockito.when(onboardingRepo.findByStatut(StatutOnboarding.EN_COURS)).thenReturn(List.of(enCours));
        Mockito.when(validationRepo.findByDemandeIdOrderByIdAsc(Mockito.anyLong())).thenReturn(List.of());
        Mockito.when(propositionEmbaucheRepo.countByStatut(StatutPropositionEnum.ACCEPTEE)).thenReturn(1L);

        DashboardService service = new DashboardService(
                demandeRepo,
                offreRepo,
                candidatureRepo,
                contratRepo,
                onboardingRepo,
                validationRepo,
                propositionEmbaucheRepo,
                parametreService);

        DashboardMetrics metrics = service.calculer();

        assertThat(metrics.demandesEnAttenteParEtape()).containsEntry("SOUMISE", 1L).containsEntry("VALIDEE_RH", 1L);
        assertThat(metrics.offresOuvertes()).isEqualTo(1L);
        assertThat(metrics.candidaturesParStatut()).containsEntry(StatutCandidature.EN_ATTENTE, 1L)
                .containsEntry(StatutCandidature.ACCEPTEE, 1L);
        assertThat(metrics.tauxCandidatureVersEmbauche()).isEqualTo(33.3);
        assertThat(metrics.contratsExpirantBientot()).isEqualTo(1L);
        assertThat(metrics.onboardingsEnCours()).isEqualTo(1L);
        assertThat(metrics.delaiMoyenValidationJours()).isNotNull();
    }
}
