package mg.itu.rh.assistant.service;

import mg.itu.rh.assistant.model.BriefingManager;
import mg.itu.rh.assistant.repository.BriefingManagerRepository;
import mg.itu.rh.assistant.repository.DocumentGenereRepository;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.conge.repository.DemandeCongeRepository;
import mg.itu.rh.contrat.model.Employe;
import mg.itu.rh.contrat.model.StatutEmploye;
import mg.itu.rh.contrat.repository.EmployeRepository;
import mg.itu.rh.socle.UtilisateurCourant;
import mg.itu.rh.socle.model.Utilisateur;
import mg.itu.rh.socle.repository.UtilisateurRepository;
import mg.itu.rh.socle.service.DocumentService;
import mg.itu.rh.temps.port.RegimeTravailPort;
import mg.itu.rh.temps.repository.PointageRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AssistantContenuServiceTest {

    @Test
    void briefingLocalEstConstituePourLaSeuleEquipeDuManager() {
        var current = mock(UtilisateurCourant.class);
        var utilisateurs = mock(UtilisateurRepository.class);
        var employes = mock(EmployeRepository.class);
        var demandes = mock(DemandeCongeRepository.class);
        var pointages = mock(PointageRepository.class);
        var briefings = mock(BriefingManagerRepository.class);
        var compte = new Utilisateur();
        compte.setId(5L);
        compte.setIdEmploye(10L);
        var membre = new Employe();
        membre.setId(20L);
        membre.setStatut(StatutEmploye.ACTIF);

        when(current.getId()).thenReturn(5L);
        when(current.getRole()).thenReturn("MANAGER");
        when(utilisateurs.findById(5L)).thenReturn(Optional.of(compte));
        when(briefings.findByManagerIdAndSemaine(eq(5L), any())).thenReturn(Optional.empty());
        when(employes.findByManagerEmployeId(10L)).thenReturn(List.of(membre));
        when(demandes.findByStatut(any())).thenReturn(List.of());
        when(pointages.findByEmployeIdAndDatePointageBetweenOrderByDatePointageAscHeureEntreeAsc(
                eq(20L), any(), any())).thenReturn(List.of());
        when(briefings.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var service = new AssistantContenuService(mock(DocumentGenereRepository.class), briefings,
                employes, utilisateurs, demandes, pointages, mock(RegimeTravailPort.class),
                current, mock(DocumentService.class));

        BriefingManager briefing = service.genererBriefingManager();

        assertThat(briefing.getSource()).isEqualTo(BriefingManager.Source.MODELE);
        assertThat(briefing.getContenu()).contains("Demandes de congé en attente de votre validation : 0")
                .contains("au moins trois retards");
        verify(employes).findByManagerEmployeId(10L);
    }

    @Test
    void briefingEstRefuseAuxRolesAutresQueManager() {
        var current = mock(UtilisateurCourant.class);
        when(current.getRole()).thenReturn("EMPLOYE");
        var service = new AssistantContenuService(mock(DocumentGenereRepository.class),
                mock(BriefingManagerRepository.class), mock(EmployeRepository.class),
                mock(UtilisateurRepository.class), mock(DemandeCongeRepository.class),
                mock(PointageRepository.class), mock(RegimeTravailPort.class), current,
                mock(DocumentService.class));

        assertThatThrownBy(service::genererBriefingManager)
                .isInstanceOf(RegleMetierException.class)
                .hasMessage("Le briefing est réservé aux managers");
    }

    @Test
    void generationHebdomadaireCreeUneFoisLeBriefingDeChaqueManagerActif() {
        var current = mock(UtilisateurCourant.class);
        var utilisateurs = mock(UtilisateurRepository.class);
        var employes = mock(EmployeRepository.class);
        var demandes = mock(DemandeCongeRepository.class);
        var pointages = mock(PointageRepository.class);
        var briefings = mock(BriefingManagerRepository.class);
        var manager = new Utilisateur();
        manager.setId(5L);
        manager.setIdEmploye(10L);
        var existing = new BriefingManager();

        when(utilisateurs.findByRoleCodeAndActifTrue("MANAGER")).thenReturn(List.of(manager));
        when(briefings.findByManagerIdAndSemaine(eq(5L), any()))
                .thenReturn(Optional.empty(), Optional.of(existing));
        when(employes.findByManagerEmployeId(10L)).thenReturn(List.of());
        when(demandes.findByStatut(any())).thenReturn(List.of());
        when(briefings.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var service = new AssistantContenuService(mock(DocumentGenereRepository.class), briefings,
                employes, utilisateurs, demandes, pointages, mock(RegimeTravailPort.class),
                current, mock(DocumentService.class));

        service.genererBriefingsHebdomadaires();
        service.genererBriefingsHebdomadaires();

        verify(briefings, times(2)).findByManagerIdAndSemaine(eq(5L), any());
        verify(briefings, times(1)).save(any());
    }
}
