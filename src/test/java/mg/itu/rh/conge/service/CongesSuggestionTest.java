package mg.itu.rh.conge.service;

import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.conge.model.TypeConge;
import mg.itu.rh.conge.port.AbsencePort;
import mg.itu.rh.conge.repository.*;
import mg.itu.rh.contrat.model.Employe;
import mg.itu.rh.contrat.repository.EmployeRepository;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.NotificationService;
import mg.itu.rh.socle.UtilisateurCourant;
import mg.itu.rh.socle.model.Utilisateur;
import mg.itu.rh.socle.repository.UtilisateurRepository;
import mg.itu.rh.temps.port.RegimeTravailPort;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CongesSuggestionTest {

    @Test
    void suggestionsClassentLesSemainesCompletesCommePontsDeNeufJours() {
        var current = mock(UtilisateurCourant.class);
        var utilisateurRepo = mock(UtilisateurRepository.class);
        var employeRepo = mock(EmployeRepository.class);
        var typeRepo = mock(TypeCongeRepository.class);
        var absencePort = mock(AbsencePort.class);
        var regimePort = mock(RegimeTravailPort.class);
        var calculService = mock(CalculCongeService.class);
        var employe = new Employe();
        employe.setId(42L);
        var user = new Utilisateur();
        user.setId(5L);
        user.setIdEmploye(42L);
        var type = new TypeConge();
        type.setId(3L);
        type.setDeduitSolde(false);

        when(current.getId()).thenReturn(5L);
        when(current.getRole()).thenReturn("EMPLOYE");
        when(utilisateurRepo.findById(5L)).thenReturn(Optional.of(user));
        when(employeRepo.findById(42L)).thenReturn(Optional.of(employe));
        when(typeRepo.findById(3L)).thenReturn(Optional.of(type));
        when(absencePort.estAbsentSurPeriode(eq(42L), any(), any())).thenReturn(false);
        when(regimePort.estJourTravaille(eq(42L), any(LocalDate.class)))
                .thenAnswer(invocation -> {
                    DayOfWeek day = invocation.<LocalDate>getArgument(1).getDayOfWeek();
                    return day != DayOfWeek.SATURDAY && day != DayOfWeek.SUNDAY;
                });
        when(calculService.calculerNombreJours(eq(42L), any(LocalDate.class), any(LocalDate.class),
                eq(false), eq(false))).thenAnswer(invocation -> {
            LocalDate debut = invocation.getArgument(1);
            LocalDate fin = invocation.getArgument(2);
            long weekdays = 0;
            for (LocalDate date = debut; !date.isAfter(fin); date = date.plusDays(1)) {
                if (date.getDayOfWeek() != DayOfWeek.SATURDAY && date.getDayOfWeek() != DayOfWeek.SUNDAY) {
                    weekdays++;
                }
            }
            return BigDecimal.valueOf(weekdays);
        });

        var service = new CongesService(mock(DemandeCongeRepository.class), typeRepo,
                mock(SoldeCongeRepository.class), mock(AbsenceRepository.class),
                mock(ValidationCongeRepository.class), mock(PeriodeBlocageCongeRepository.class),
                employeRepo, utilisateurRepo, current, mock(AccessGuard.class), calculService,
                absencePort, regimePort, mock(JournalService.class), mock(NotificationService.class),
                mock(mg.itu.rh.dossier.service.HistoriqueEmployeService.class),
                mock(mg.itu.rh.conge.service.RemplacantService.class));

        LocalDate apres = LocalDate.now().with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY));
        var suggestions = service.suggererPeriodes(3L, 5, apres);

        assertThat(suggestions).hasSize(3);
        assertThat(suggestions.get(0).debut().getDayOfWeek()).isEqualTo(DayOfWeek.MONDAY);
        assertThat(suggestions.get(0).joursRepos()).isEqualTo(9);
        assertThat(suggestions.get(0).message()).isEqualTo("5 jours de congé pour 9 jours de repos");
    }
}
