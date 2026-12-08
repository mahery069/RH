package mg.itu.rh.temps.service;

import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.conge.port.AbsencePort;
import mg.itu.rh.contrat.model.Employe;
import mg.itu.rh.contrat.model.StatutEmploye;
import mg.itu.rh.contrat.repository.EmployeRepository;
import mg.itu.rh.temps.dto.ControleClotureTemps;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.NotificationService;
import mg.itu.rh.socle.UtilisateurCourant;
import mg.itu.rh.socle.model.Role;
import mg.itu.rh.socle.model.Utilisateur;
import mg.itu.rh.socle.repository.UtilisateurRepository;
import mg.itu.rh.temps.model.AnomaliePointage;
import mg.itu.rh.temps.model.Pointage;
import mg.itu.rh.temps.port.RegimeTravailPort;
import mg.itu.rh.temps.repository.*;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PointageAutomatisationTest {

    @Test
    void managerEstAlerteUneSeuleFoisApresTroisRetardsSurTrenteJours() {
        var pointageRepo = mock(PointageRepository.class);
        var anomalieRepo = mock(AnomaliePointageRepository.class);
        var regimePort = mock(RegimeTravailPort.class);
        var employeRepo = mock(EmployeRepository.class);
        var utilisateurs = mock(UtilisateurRepository.class);
        var notifications = mock(NotificationService.class);
        var employe = new Employe();
        employe.setId(42L);
        employe.setNom("Rabe");
        employe.setPrenom("Jean");
        employe.setManagerEmployeId(10L);
        employe.setStatut(StatutEmploye.ACTIF);
        var role = new Role();
        role.setCode("MANAGER");
        var manager = new Utilisateur();
        manager.setId(5L);
        manager.setActif(true);
        manager.setRole(role);
        LocalDate fin = LocalDate.now().minusDays(1);
        List<Pointage> pointages = new ArrayList<>();
        for (int i = 1; i <= 3; i++) {
            LocalDate date = fin.minusDays(i);
            Pointage pointage = new Pointage();
            pointage.setEmploye(employe);
            pointage.setDatePointage(date);
            pointage.setHeureEntree(LocalTime.of(9, 0));
            pointage.setAVerifier(false);
            pointages.add(pointage);
        }
        var horaires = new mg.itu.rh.temps.model.RegimeJour();
        horaires.setHeureDebut(LocalTime.of(8, 0));
        var regime = new RegimeTravailPort.RegimeInfo(3L, "STD", "Standard", 8.0, 40.0, 0);

        when(employeRepo.findByStatut(StatutEmploye.ACTIF)).thenReturn(List.of(employe));
        when(pointageRepo.findByEmployeIdAndDatePointageBetweenOrderByDatePointageAscHeureEntreeAsc(
                eq(42L), any(LocalDate.class), any(LocalDate.class))).thenReturn(pointages);
        when(regimePort.regimeActif(eq(42L), any(LocalDate.class))).thenReturn(Optional.of(regime));
        when(regimePort.horairesDuJour(eq(3L), any(Integer.class))).thenReturn(Optional.of(horaires));
        when(anomalieRepo.existsByEmployeIdAndDateBetweenAndType(eq(42L), any(LocalDate.class),
                any(LocalDate.class), eq(AnomaliePointage.TypeAnomalie.RETARD_RECURRENT)))
                .thenReturn(false, true);
        when(utilisateurs.findByIdEmploye(10L)).thenReturn(Optional.of(manager));

        var pointageService = service(pointageRepo, anomalieRepo, regimePort, employeRepo,
                mock(UtilisateurCourant.class), utilisateurs, notifications);
        pointageService.alerterRetardsRecurrentAuManager();
        pointageService.alerterRetardsRecurrentAuManager();

        verify(notifications, times(1)).notifier(eq(5L), contains("trois retards"), eq("/temps/pointages"));
        verify(anomalieRepo, times(1)).save(argThat(a ->
                a.getType() == AnomaliePointage.TypeAnomalie.RETARD_RECURRENT
                        && a.getStatut() == AnomaliePointage.Statut.OUVERTE));
    }

    @Test
    void sortieOublieeEstProposeeEtSignaleeSansEtreConfirmeeDoffice() {
        var pointageRepo = mock(PointageRepository.class);
        var anomalieRepo = mock(AnomaliePointageRepository.class);
        var regimePort = mock(RegimeTravailPort.class);
        var employe = new Employe();
        employe.setId(42L);
        var pointage = new Pointage();
        pointage.setId(7L);
        pointage.setEmploye(employe);
        pointage.setDatePointage(LocalDate.now().minusDays(1));
        pointage.setHeureEntree(LocalTime.of(9, 0));
        pointage.setStatut(Pointage.Statut.SAISI);
        pointage.setAVerifier(false);

        when(pointageRepo.findByDatePointageBetween(pointage.getDatePointage(), pointage.getDatePointage()))
                .thenReturn(List.of(pointage));
        when(anomalieRepo.existsByEmployeIdAndDateAndType(42L, pointage.getDatePointage(),
                AnomaliePointage.TypeAnomalie.AUTO_CLOTURE_SORTIE_OUBLIEE)).thenReturn(false);
        when(regimePort.heureFinTheorique(42L, pointage.getDatePointage()))
                .thenReturn(Optional.of(LocalTime.of(17, 0)));

        service(pointageRepo, anomalieRepo, regimePort, mock(EmployeRepository.class),
                mock(UtilisateurCourant.class), mock(UtilisateurRepository.class))
                .proposerSortiesAutomatiquesOubliees();

        assertThat(pointage.getHeureSortie()).isEqualTo(LocalTime.of(17, 0));
        assertThat(pointage.getAVerifier()).isTrue();
        assertThat(pointage.getStatut()).isEqualTo(Pointage.Statut.ANOMALIE);
        var captor = org.mockito.ArgumentCaptor.forClass(AnomaliePointage.class);
        verify(anomalieRepo).save(captor.capture());
        assertThat(captor.getValue().getType())
                .isEqualTo(AnomaliePointage.TypeAnomalie.AUTO_CLOTURE_SORTIE_OUBLIEE);
        assertThat(captor.getValue().getStatut()).isEqualTo(AnomaliePointage.Statut.OUVERTE);
    }

    @Test
    void rhPeutCorrigerLaSortieEtCloreLaConfirmation() {
        var pointageRepo = mock(PointageRepository.class);
        var anomalieRepo = mock(AnomaliePointageRepository.class);
        var current = mock(UtilisateurCourant.class);
        var utilisateurs = mock(UtilisateurRepository.class);
        var user = new Utilisateur();
        user.setId(8L);
        var employe = new Employe();
        employe.setId(42L);
        var pointage = new Pointage();
        pointage.setId(7L);
        pointage.setEmploye(employe);
        pointage.setHeureEntree(LocalTime.of(9, 0));
        pointage.setHeureSortie(LocalTime.of(17, 0));
        pointage.setAVerifier(true);
        var anomalie = new AnomaliePointage();
        anomalie.setId(9L);
        anomalie.setPointage(pointage);
        anomalie.setType(AnomaliePointage.TypeAnomalie.AUTO_CLOTURE_SORTIE_OUBLIEE);
        anomalie.setStatut(AnomaliePointage.Statut.OUVERTE);

        when(current.getId()).thenReturn(8L);
        when(current.getRole()).thenReturn("RH");
        when(utilisateurs.findById(8L)).thenReturn(Optional.of(user));
        when(anomalieRepo.findById(9L)).thenReturn(Optional.of(anomalie));
        when(anomalieRepo.save(anomalie)).thenReturn(anomalie);

        service(pointageRepo, anomalieRepo, mock(RegimeTravailPort.class),
                mock(EmployeRepository.class), current, utilisateurs)
                .traiterAnomalie(9L, true, "Heure corrigée par la RH", LocalTime.of(17, 30));

        assertThat(pointage.getHeureSortie()).isEqualTo(LocalTime.of(17, 30));
        assertThat(pointage.getAVerifier()).isFalse();
        assertThat(pointage.getStatut()).isEqualTo(Pointage.Statut.CORRIGE);
        assertThat(anomalie.getStatut()).isEqualTo(AnomaliePointage.Statut.CORRIGEE);
        verify(pointageRepo).save(pointage);
    }

    @Test
    void uneSortieAutomatiqueNePeutPasEtreIgnoreeSansTraitement() {
        var anomalieRepo = mock(AnomaliePointageRepository.class);
        var anomalie = new AnomaliePointage();
        anomalie.setId(9L);
        anomalie.setType(AnomaliePointage.TypeAnomalie.AUTO_CLOTURE_SORTIE_OUBLIEE);
        anomalie.setStatut(AnomaliePointage.Statut.OUVERTE);
        when(anomalieRepo.findById(9L)).thenReturn(Optional.of(anomalie));
        var current = mock(UtilisateurCourant.class);
        when(current.getRole()).thenReturn("RH");

        var service = service(mock(PointageRepository.class), anomalieRepo,
                mock(RegimeTravailPort.class), mock(EmployeRepository.class),
                current, mock(UtilisateurRepository.class));

        assertThatThrownBy(() -> service.traiterAnomalie(9L, false, "Ignorer", null))
                .hasMessage("La sortie proposée doit être confirmée ou corrigée avant clôture");
        assertThat(anomalie.getStatut()).isEqualTo(AnomaliePointage.Statut.OUVERTE);
    }

    @Test
    void precontroleDeClotureExposeLesTroisTypesDeBlocage() {
        var pointageRepo = mock(PointageRepository.class);
        var anomalieRepo = mock(AnomaliePointageRepository.class);
        var anomalie = new AnomaliePointage();
        anomalie.setStatut(AnomaliePointage.Statut.OUVERTE);
        var ouvert = new Pointage();
        ouvert.setHeureSortie(null);
        ouvert.setAVerifier(true);
        var termine = new Pointage();
        termine.setHeureSortie(LocalTime.of(17, 0));
        termine.setAVerifier(false);
        when(anomalieRepo.findByDateBetween(LocalDate.of(2025, 5, 1), LocalDate.of(2025, 5, 31)))
                .thenReturn(List.of(anomalie));
        when(pointageRepo.findByDatePointageBetween(LocalDate.of(2025, 5, 1), LocalDate.of(2025, 5, 31)))
                .thenReturn(List.of(ouvert, termine));

        PointageService service = service(pointageRepo, anomalieRepo,
                mock(RegimeTravailPort.class), mock(EmployeRepository.class),
                mock(UtilisateurCourant.class), mock(UtilisateurRepository.class));
        ControleClotureTemps controle = service.precontrolerCloture(2025, 5);

        assertThat(controle.anomaliesOuvertes()).isEqualTo(1);
        assertThat(controle.sessionsOuvertes()).isEqualTo(1);
        assertThat(controle.pointagesAConfirmer()).isEqualTo(1);
        assertThat(controle.peutCloturer()).isFalse();
    }

    @Test
    void precontroleRefuseUnePeriodeInvalide() {
        PointageService service = service(mock(PointageRepository.class),
                mock(AnomaliePointageRepository.class), mock(RegimeTravailPort.class),
                mock(EmployeRepository.class), mock(UtilisateurCourant.class),
                mock(UtilisateurRepository.class));

        assertThatThrownBy(() -> service.precontrolerCloture(2025, 13))
                .hasMessage("Période invalide");
    }

    private PointageService service(PointageRepository pointageRepo, AnomaliePointageRepository anomalieRepo,
                                    RegimeTravailPort regimePort, EmployeRepository employeRepo,
                                    UtilisateurCourant courant, UtilisateurRepository utilisateurRepo) {
        return service(pointageRepo, anomalieRepo, regimePort, employeRepo, courant, utilisateurRepo,
                mock(NotificationService.class));
    }

    private PointageService service(PointageRepository pointageRepo, AnomaliePointageRepository anomalieRepo,
                                    RegimeTravailPort regimePort, EmployeRepository employeRepo,
                                    UtilisateurCourant courant, UtilisateurRepository utilisateurRepo,
                                    NotificationService notifications) {
        return new PointageService(pointageRepo, anomalieRepo, employeRepo,
                mock(EmployeSiteRepository.class), mock(AppareilEmployeRepository.class),
                mock(JetonQrUtiliseRepository.class), mock(ClotureTempsRepository.class),
                regimePort, mock(AbsencePort.class), courant, utilisateurRepo,
                notifications, mock(AccessGuard.class), mock(JournalService.class),
                mock(JetonQrService.class), mock(PointageFlux.class));
    }
}
