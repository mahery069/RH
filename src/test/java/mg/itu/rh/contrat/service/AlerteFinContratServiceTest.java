package mg.itu.rh.contrat.service;

import mg.itu.rh.contrat.model.Contrat;
import mg.itu.rh.contrat.model.StatutContrat;
import mg.itu.rh.contrat.repository.AlerteContratRepository;
import mg.itu.rh.contrat.repository.ContratRepository;
import mg.itu.rh.socle.NotificationService;
import mg.itu.rh.socle.ParametreService;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AlerteFinContratServiceTest {

    @Test
    void verifierContratsExpirant_creeDesAlertesJ30EtJ7EtDedup() {
        ContratRepository contratRepo = mock(ContratRepository.class);
        AlerteContratRepository alerteRepo = mock(AlerteContratRepository.class);
        NotificationService notificationService = mock(NotificationService.class);
        ParametreService parametreService = mock(ParametreService.class);

        when(parametreService.getIntObligatoireAvecFallback(
                30, "ALERTE_FIN_CONTRAT_JOURS_30", "DELAI_ALERTE_FIN_CONTRAT_JOURS")).thenReturn(30);
        when(parametreService.getIntObligatoireAvecFallback(
                7, "ALERTE_FIN_CONTRAT_JOURS_7")).thenReturn(7);

        Contrat c1 = new Contrat();
        c1.setId(1L);
        c1.setNumero("CTR-0001");
        c1.setStatut(StatutContrat.SIGNE);
        c1.setDateFin(LocalDate.now().plusDays(30));

        Contrat c2 = new Contrat();
        c2.setId(2L);
        c2.setNumero("CTR-0002");
        c2.setStatut(StatutContrat.SIGNE);
        c2.setDateFin(LocalDate.now().plusDays(7));

        when(contratRepo.findContratsExpirantBientot(eq(StatutContrat.SIGNE), any(), any()))
                .thenReturn(List.of(c1, c2));
        when(alerteRepo.existsByContratIdAndJoursRestants(1L, 30)).thenReturn(false);
        when(alerteRepo.existsByContratIdAndJoursRestants(2L, 7)).thenReturn(false);

        AlerteFinContratService service = new AlerteFinContratService(contratRepo, alerteRepo, notificationService, parametreService);

        assertDoesNotThrow(service::verifierContratsExpirant);

        verify(notificationService).notifierRole(eq("RH"), contains("CTR-0001"), contains("/contrats/1"));
        verify(notificationService).notifierRole(eq("RH"), contains("CTR-0002"), contains("/contrats/2"));
    }
}
