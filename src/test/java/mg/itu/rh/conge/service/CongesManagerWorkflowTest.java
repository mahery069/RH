package mg.itu.rh.conge.service;

import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.conge.model.DemandeConge;
import mg.itu.rh.conge.model.Absence;
import mg.itu.rh.conge.model.SoldeConge;
import mg.itu.rh.conge.model.TypeConge;
import mg.itu.rh.conge.model.ValidationConge;
import mg.itu.rh.conge.port.AbsencePort;
import mg.itu.rh.conge.repository.*;
import mg.itu.rh.contrat.model.Employe;
import mg.itu.rh.contrat.model.StatutEmploye;
import mg.itu.rh.contrat.repository.EmployeRepository;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.NotificationService;
import mg.itu.rh.socle.UtilisateurCourant;
import mg.itu.rh.socle.model.Utilisateur;
import mg.itu.rh.socle.repository.UtilisateurRepository;
import mg.itu.rh.temps.port.RegimeTravailPort;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.time.LocalDate;
import java.time.YearMonth;
import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CongesManagerWorkflowTest {

    @Test
    void managerApprouveUniquementUneDemandeDeSonEquipe() {
        var demandeRepo = mock(DemandeCongeRepository.class);
        var validationRepo = mock(ValidationCongeRepository.class);
        var employeRepo = mock(EmployeRepository.class);
        var utilisateurRepo = mock(UtilisateurRepository.class);
        var courant = mock(UtilisateurCourant.class);
        var manager = employe(10L, null);
        var employe = employe(20L, 10L);
        var compteManager = new Utilisateur();
        compteManager.setId(5L);
        compteManager.setIdEmploye(manager.getId());
        var demande = new DemandeConge();
        demande.setId(7L);
        demande.setEmploye(employe);
        demande.setStatut(DemandeConge.Statut.SOUMISE);

        when(courant.getId()).thenReturn(5L);
        when(courant.getRole()).thenReturn("MANAGER");
        when(utilisateurRepo.findById(5L)).thenReturn(Optional.of(compteManager));
        when(employeRepo.findById(10L)).thenReturn(Optional.of(manager));
        when(demandeRepo.findById(7L)).thenReturn(Optional.of(demande));
        when(demandeRepo.save(demande)).thenReturn(demande);

        var service = service(demandeRepo, validationRepo, employeRepo, utilisateurRepo, courant);
        service.traiterParManager(7L, true, null);

        assertThat(demande.getStatut()).isEqualTo(DemandeConge.Statut.VALIDEE_MANAGER);
        var captor = org.mockito.ArgumentCaptor.forClass(ValidationConge.class);
        verify(validationRepo).save(captor.capture());
        assertThat(captor.getValue().getEtape()).isEqualTo(ValidationConge.Etape.MANAGER);
        assertThat(captor.getValue().getDecision()).isEqualTo(ValidationConge.Decision.APPROUVEE);
        verifyNoMoreInteractions(validationRepo);
    }

    @Test
    void managerNePeutPasValiderLaDemandeDuneAutreEquipe() {
        var demandeRepo = mock(DemandeCongeRepository.class);
        var employeRepo = mock(EmployeRepository.class);
        var utilisateurRepo = mock(UtilisateurRepository.class);
        var courant = mock(UtilisateurCourant.class);
        var compteManager = new Utilisateur();
        compteManager.setId(5L);
        compteManager.setIdEmploye(10L);
        var demande = new DemandeConge();
        demande.setId(7L);
        demande.setEmploye(employe(20L, 30L));
        demande.setStatut(DemandeConge.Statut.SOUMISE);

        when(courant.getId()).thenReturn(5L);
        when(courant.getRole()).thenReturn("MANAGER");
        when(utilisateurRepo.findById(5L)).thenReturn(Optional.of(compteManager));
        when(employeRepo.findById(10L)).thenReturn(Optional.of(employe(10L, null)));
        when(demandeRepo.findById(7L)).thenReturn(Optional.of(demande));

        var service = service(demandeRepo, mock(ValidationCongeRepository.class), employeRepo,
                utilisateurRepo, courant);

        assertThatThrownBy(() -> service.traiterParManager(7L, true, null))
                .hasMessage("Cette demande ne relève pas de votre validation");
        verify(demandeRepo, never()).save(any());
    }

    @Test
    void annulationDunCongeApprouveRestitueLeSoldeEtSupprimeLabsence() {
        var demandeRepo = mock(DemandeCongeRepository.class);
        var validationRepo = mock(ValidationCongeRepository.class);
        var employeRepo = mock(EmployeRepository.class);
        var utilisateurRepo = mock(UtilisateurRepository.class);
        var soldeRepo = mock(SoldeCongeRepository.class);
        var absenceRepo = mock(AbsenceRepository.class);
        var calculService = mock(CalculCongeService.class);
        var courant = mock(UtilisateurCourant.class);
        var employe = employe(20L, null);
        var compte = new Utilisateur();
        compte.setId(5L);
        compte.setIdEmploye(20L);
        var type = new TypeConge();
        type.setId(3L);
        type.setDeduitSolde(true);
        var demande = new DemandeConge();
        demande.setId(7L);
        demande.setEmploye(employe);
        demande.setTypeConge(type);
        demande.setNbJours(BigDecimal.valueOf(2));
        demande.setDateDebut(LocalDate.now().plusDays(5));
        demande.setStatut(DemandeConge.Statut.APPROUVEE);
        var solde = new SoldeConge();
        solde.setId(9L);
        var absence = new Absence();

        when(courant.getId()).thenReturn(5L);
        when(courant.getRole()).thenReturn("EMPLOYE");
        when(utilisateurRepo.findById(5L)).thenReturn(Optional.of(compte));
        when(employeRepo.findById(20L)).thenReturn(Optional.of(employe));
        when(demandeRepo.findById(7L)).thenReturn(Optional.of(demande));
        when(demandeRepo.save(demande)).thenReturn(demande);
        when(soldeRepo.findByEmployeIdAndTypeCongeIdAndAnnee(20L, 3L,
                demande.getDateDebut().getYear())).thenReturn(Optional.of(solde));
        when(absenceRepo.findByDemandeCongeId(7L)).thenReturn(java.util.List.of(absence));

        var service = new CongesService(demandeRepo, mock(TypeCongeRepository.class), soldeRepo,
                absenceRepo, validationRepo, mock(PeriodeBlocageCongeRepository.class), employeRepo,
                utilisateurRepo, courant, mock(AccessGuard.class), calculService, mock(AbsencePort.class),
                mock(RegimeTravailPort.class), mock(JournalService.class), mock(NotificationService.class),
                mock(mg.itu.rh.dossier.service.HistoriqueEmployeService.class),
                mock(mg.itu.rh.conge.service.RemplacantService.class));

        service.annuler(7L, "Changement de planning");

        assertThat(demande.getStatut()).isEqualTo(DemandeConge.Statut.ANNULEE);
        verify(calculService).enregistrerMouvement(9L, mg.itu.rh.conge.model.MouvementSolde.TypeMouvement.ANNULATION,
                BigDecimal.valueOf(2), "Annulation du congé approuvé", 7L);
        verify(absenceRepo).deleteAll(java.util.List.of(absence));
    }

    @Test
    void affectationManagerInterditUneBoucleHierarchique() {
        var employeRepo = mock(EmployeRepository.class);
        var employe = employe(20L, null);
        var manager = employe(10L, 20L);
        manager.setStatut(StatutEmploye.ACTIF);
        when(employeRepo.findById(20L)).thenReturn(Optional.of(employe));
        when(employeRepo.findById(10L)).thenReturn(Optional.of(manager));
        var courant = mock(UtilisateurCourant.class);
        when(courant.getRole()).thenReturn("RH");
        var service = service(mock(DemandeCongeRepository.class), mock(ValidationCongeRepository.class),
                employeRepo, mock(UtilisateurRepository.class), courant);

        assertThatThrownBy(() -> service.affecterManager(20L, 10L))
                .hasMessage("Cette affectation créerait une boucle hiérarchique");
    }

    @Test
    void planningEquipeAutoriseLeRoleRhSansEmployeAssocie() {
        var demandeRepo = mock(DemandeCongeRepository.class);
        var validationRepo = mock(ValidationCongeRepository.class);
        var employeRepo = mock(EmployeRepository.class);
        var utilisateurRepo = mock(UtilisateurRepository.class);
        var courant = mock(UtilisateurCourant.class);
        var accessGuard = mock(AccessGuard.class);
        var absencePort = mock(AbsencePort.class);
        var regimePort = mock(RegimeTravailPort.class);

        var employe = employe(20L, null);
        employe.setStatut(StatutEmploye.ACTIF);
        var compteRh = new Utilisateur();
        compteRh.setId(5L);

        when(courant.getId()).thenReturn(5L);
        when(courant.getRole()).thenReturn("RH");
        when(utilisateurRepo.findById(5L)).thenReturn(Optional.of(compteRh));
        when(employeRepo.findByStatut(StatutEmploye.ACTIF)).thenReturn(java.util.List.of(employe));
        when(regimePort.estJourTravaille(eq(20L), any(LocalDate.class))).thenReturn(true);
        when(absencePort.estAbsent(eq(20L), any(LocalDate.class))).thenReturn(false);
        when(demandeRepo.findByEmployeId(20L)).thenReturn(java.util.List.of());

        var service = new CongesService(demandeRepo, mock(TypeCongeRepository.class),
                mock(SoldeCongeRepository.class), mock(AbsenceRepository.class), validationRepo,
                mock(PeriodeBlocageCongeRepository.class), employeRepo, utilisateurRepo, courant,
                accessGuard, mock(CalculCongeService.class), absencePort, regimePort,
                mock(JournalService.class), mock(NotificationService.class),
                mock(mg.itu.rh.dossier.service.HistoriqueEmployeService.class),
                mock(mg.itu.rh.conge.service.RemplacantService.class));

        var presence = service.presenceEquipe(YearMonth.of(2026, 11));

        assertThat(presence).isNotEmpty();
        assertThat(presence.getFirst().tauxPresence()).isEqualTo(100);
        verify(accessGuard).requireRole("EMPLOYE", "MANAGER", "RH", "ADMIN");
    }

    @Test
    void presenceEquipePrendEnCompteLesCongesValidesParLeManager() {
        var demandeRepo = mock(DemandeCongeRepository.class);
        var validationRepo = mock(ValidationCongeRepository.class);
        var employeRepo = mock(EmployeRepository.class);
        var utilisateurRepo = mock(UtilisateurRepository.class);
        var courant = mock(UtilisateurCourant.class);
        var accessGuard = mock(AccessGuard.class);
        var absencePort = mock(AbsencePort.class);
        var regimePort = mock(RegimeTravailPort.class);

        var manager = employe(10L, null);
        manager.setStatut(StatutEmploye.ACTIF);
        var employe = employe(20L, 10L);
        employe.setStatut(StatutEmploye.ACTIF);
        var compteManager = new Utilisateur();
        compteManager.setId(5L);
        compteManager.setIdEmploye(10L);

        var demande = new DemandeConge();
        demande.setEmploye(employe);
        demande.setStatut(DemandeConge.Statut.VALIDEE_MANAGER);
        demande.setDateDebut(LocalDate.of(2026, 11, 15));
        demande.setDateFin(LocalDate.of(2026, 11, 18));

        when(courant.getId()).thenReturn(5L);
        when(courant.getRole()).thenReturn("MANAGER");
        when(utilisateurRepo.findById(5L)).thenReturn(Optional.of(compteManager));
        when(employeRepo.findById(10L)).thenReturn(Optional.of(manager));
        when(employeRepo.findByManagerEmployeId(10L)).thenReturn(java.util.List.of(employe));
        when(regimePort.estJourTravaille(eq(20L), any(LocalDate.class))).thenReturn(true);
        when(absencePort.estAbsent(eq(20L), any(LocalDate.class))).thenReturn(false);
        when(demandeRepo.findByEmployeId(20L)).thenReturn(java.util.List.of(demande));

        var service = new CongesService(demandeRepo, mock(TypeCongeRepository.class),
                mock(SoldeCongeRepository.class), mock(AbsenceRepository.class), validationRepo,
                mock(PeriodeBlocageCongeRepository.class), employeRepo, utilisateurRepo, courant,
                accessGuard, mock(CalculCongeService.class), absencePort, regimePort,
                mock(JournalService.class), mock(NotificationService.class),
                mock(mg.itu.rh.dossier.service.HistoriqueEmployeService.class),
                mock(mg.itu.rh.conge.service.RemplacantService.class));

        var presence = service.presenceEquipe(YearMonth.of(2026, 11));

        assertThat(presence).isNotEmpty();
        assertThat(presence.stream().filter(j -> j.date().equals(LocalDate.of(2026, 11, 15))).findFirst())
                .isPresent();
        assertThat(presence.stream().filter(j -> j.date().equals(LocalDate.of(2026, 11, 15))).findFirst().get().tauxPresence())
                .isZero();
    }

    private static Employe employe(Long id, Long managerId) {
        Employe employe = new Employe();
        employe.setId(id);
        employe.setManagerEmployeId(managerId);
        return employe;
    }

    private static CongesService service(DemandeCongeRepository demandeRepo,
                                         ValidationCongeRepository validationRepo,
                                         EmployeRepository employeRepo,
                                         UtilisateurRepository utilisateurRepo,
                                         UtilisateurCourant courant) {
        return new CongesService(demandeRepo, mock(TypeCongeRepository.class),
                mock(SoldeCongeRepository.class), mock(AbsenceRepository.class), validationRepo,
                mock(PeriodeBlocageCongeRepository.class), employeRepo, utilisateurRepo, courant,
                mock(AccessGuard.class), mock(CalculCongeService.class), mock(AbsencePort.class),
                mock(RegimeTravailPort.class), mock(JournalService.class), mock(NotificationService.class),
                mock(mg.itu.rh.dossier.service.HistoriqueEmployeService.class),
                mock(mg.itu.rh.conge.service.RemplacantService.class));
    }
}
