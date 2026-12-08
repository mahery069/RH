package mg.itu.rh.conge.service;

import mg.itu.rh.conge.port.AbsencePort;
import mg.itu.rh.conge.repository.DemandeCongeRepository;
import mg.itu.rh.conge.repository.DroitCongeRepository;
import mg.itu.rh.conge.repository.MouvementSoldeRepository;
import mg.itu.rh.conge.repository.SoldeCongeRepository;
import mg.itu.rh.contrat.repository.ContratRepository;
import mg.itu.rh.contrat.repository.EmployeRepository;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.temps.port.RegimeTravailPort;
import mg.itu.rh.temps.repository.PointageRepository;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CalculCongeServiceTest {

    @Test
    void simulationCompteLesJoursOuvresEtLesDemiJournees() {
        AbsencePort absences = mock(AbsencePort.class);
        RegimeTravailPort regimes = mock(RegimeTravailPort.class);
        when(regimes.estJourTravaille(org.mockito.ArgumentMatchers.eq(42L), any(LocalDate.class)))
                .thenAnswer(invocation -> {
                    DayOfWeek jour = invocation.<LocalDate>getArgument(1).getDayOfWeek();
                    return jour != DayOfWeek.SATURDAY && jour != DayOfWeek.SUNDAY;
                });
        when(absences.estAbsent(org.mockito.ArgumentMatchers.eq(42L), any(LocalDate.class))).thenReturn(false);
        CalculCongeService service = new CalculCongeService(
                mock(SoldeCongeRepository.class), mock(MouvementSoldeRepository.class),
                absences, regimes, mock(EmployeRepository.class), mock(ContratRepository.class),
                mock(DroitCongeRepository.class), mock(DemandeCongeRepository.class),
                mock(PointageRepository.class), mock(JournalService.class));

        var jours = service.calculerNombreJours(42L,
                LocalDate.of(2025, 3, 3), LocalDate.of(2025, 3, 7), true, true);

        assertThat(jours).isEqualByComparingTo("4.0");
    }

    @Test
    void simulationExclutLesJoursDejaAbsents() {
        AbsencePort absences = mock(AbsencePort.class);
        RegimeTravailPort regimes = mock(RegimeTravailPort.class);
        when(regimes.estJourTravaille(org.mockito.ArgumentMatchers.eq(42L), any(LocalDate.class))).thenReturn(true);
        when(absences.estAbsent(42L, LocalDate.of(2025, 3, 4))).thenReturn(true);
        when(absences.estAbsent(42L, LocalDate.of(2025, 3, 3))).thenReturn(false);
        CalculCongeService service = new CalculCongeService(
                mock(SoldeCongeRepository.class), mock(MouvementSoldeRepository.class),
                absences, regimes, mock(EmployeRepository.class), mock(ContratRepository.class),
                mock(DroitCongeRepository.class), mock(DemandeCongeRepository.class),
                mock(PointageRepository.class), mock(JournalService.class));

        var jours = service.calculerNombreJours(42L,
                LocalDate.of(2025, 3, 3), LocalDate.of(2025, 3, 4), false, false);

        assertThat(jours).isEqualByComparingTo("1");
    }

    @Test
    void deuxDemiJourneesSurLaMemeDateComptentUneJournee() {
        AbsencePort absences = mock(AbsencePort.class);
        RegimeTravailPort regimes = mock(RegimeTravailPort.class);
        when(regimes.estJourTravaille(42L, LocalDate.of(2025, 3, 3))).thenReturn(true);
        when(absences.estAbsent(42L, LocalDate.of(2025, 3, 3))).thenReturn(false);
        CalculCongeService service = new CalculCongeService(
                mock(SoldeCongeRepository.class), mock(MouvementSoldeRepository.class),
                absences, regimes, mock(EmployeRepository.class), mock(ContratRepository.class),
                mock(DroitCongeRepository.class), mock(DemandeCongeRepository.class),
                mock(PointageRepository.class), mock(JournalService.class));

        var jours = service.calculerNombreJours(42L,
                LocalDate.of(2025, 3, 3), LocalDate.of(2025, 3, 3), true, true);

        assertThat(jours).isEqualByComparingTo("1");
    }
}
