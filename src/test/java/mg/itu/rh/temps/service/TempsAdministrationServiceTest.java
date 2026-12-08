package mg.itu.rh.temps.service;

import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.contrat.model.Employe;
import mg.itu.rh.contrat.model.StatutEmploye;
import mg.itu.rh.contrat.repository.EmployeRepository;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.temps.model.EmployeRegime;
import mg.itu.rh.temps.model.JourFerie;
import mg.itu.rh.temps.model.PlanningException;
import mg.itu.rh.temps.model.RegimeTravail;
import mg.itu.rh.temps.model.SiteTravail;
import mg.itu.rh.temps.repository.EmployeRegimeRepository;
import mg.itu.rh.temps.repository.EmployeSiteRepository;
import mg.itu.rh.temps.repository.JourFerieRepository;
import mg.itu.rh.temps.repository.PlanningExceptionRepository;
import mg.itu.rh.temps.repository.RegimeJourRepository;
import mg.itu.rh.temps.repository.RegimeTravailRepository;
import mg.itu.rh.temps.repository.SiteTravailRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class TempsAdministrationServiceTest {

    @Test
    void creeUnRegimeAvecHorairesCohérents() {
        var regimes = mock(RegimeTravailRepository.class);
        var jours = mock(RegimeJourRepository.class);
        when(regimes.findByCode("STANDARD")).thenReturn(Optional.empty());
        when(regimes.save(any())).thenAnswer(invocation -> {
            RegimeTravail regime = invocation.getArgument(0);
            regime.setId(3L);
            return regime;
        });

        var service = service(regimes, jours, mock(EmployeRegimeRepository.class),
                mock(EmployeSiteRepository.class), mock(EmployeRepository.class));

        RegimeTravail regime = service.creerRegime("standard", "Standard 40h",
                BigDecimal.valueOf(8), BigDecimal.valueOf(40), 5, List.of(1, 2, 3, 4, 5),
                LocalTime.of(8, 0), LocalTime.of(17, 0), 60);

        assertThat(regime.getCode()).isEqualTo("STANDARD");
        verify(jours, times(5)).save(any());
    }

    @Test
    void refuseUnRegimeDontLesHeuresHebdomadairesNeCorrespondentPasAuxJours() {
        var regimes = mock(RegimeTravailRepository.class);
        var service = service(regimes, mock(RegimeJourRepository.class),
                mock(EmployeRegimeRepository.class), mock(EmployeSiteRepository.class),
                mock(EmployeRepository.class));

        assertThatThrownBy(() -> service.creerRegime("X", "Régime", BigDecimal.valueOf(8),
                BigDecimal.valueOf(35), 5, List.of(1, 2, 3, 4, 5),
                LocalTime.of(8, 0), LocalTime.of(17, 0), 60))
                .isInstanceOf(RegleMetierException.class)
                .hasMessage("Les horaires quotidiens et hebdomadaires ne correspondent pas aux durées déclarées");
        verify(regimes, never()).save(any());
    }

    @Test
    void nouvelleAffectationFermeLaPrecedenteSansChevauchement() {
        var employes = mock(EmployeRepository.class);
        var regimes = mock(RegimeTravailRepository.class);
        var affectations = mock(EmployeRegimeRepository.class);
        var employe = new Employe();
        employe.setId(12L);
        employe.setMatricule("EMP-12");
        employe.setStatut(StatutEmploye.ACTIF);
        var regime = new RegimeTravail();
        regime.setId(4L);
        regime.setCode("STANDARD");
        regime.setActif(true);
        var ancienne = new EmployeRegime();
        ancienne.setDateDebut(LocalDate.of(2020, 1, 1));

        when(employes.findById(12L)).thenReturn(Optional.of(employe));
        when(regimes.findById(4L)).thenReturn(Optional.of(regime));
        when(affectations.findByEmployeIdOrderByDateDebutDesc(12L)).thenReturn(List.of(ancienne));
        when(affectations.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var service = service(regimes, mock(RegimeJourRepository.class), affectations,
                mock(EmployeSiteRepository.class), employes);
        LocalDate debut = LocalDate.now().plusDays(1);

        service.affecterRegime(12L, 4L, debut);

        assertThat(ancienne.getDateFin()).isEqualTo(debut.minusDays(1));
        verify(affectations).save(argThat(a -> a.getDateDebut().equals(debut)
                && a.getEmploye().equals(employe) && a.getRegime().equals(regime)));
    }

    @Test
    void refuseTravailSpecialSansHoraires() {
        var planning = mock(PlanningExceptionRepository.class);
        var service = service(mock(RegimeTravailRepository.class), mock(RegimeJourRepository.class),
                mock(EmployeRegimeRepository.class), mock(EmployeSiteRepository.class),
                mock(EmployeRepository.class), mock(JourFerieRepository.class), planning);

        assertThatThrownBy(() -> service.enregistrerException(null, 12L, LocalDate.now().plusDays(1),
                PlanningException.TypeException.TRAVAIL_SPECIAL, null, null, null))
                .isInstanceOf(RegleMetierException.class)
                .hasMessage("Les informations de l'exception de planning sont invalides");
        verify(planning, never()).save(any());
    }

    @Test
    void enregistreUnJourDeReposSansHorairesEtJournalise() {
        var employes = mock(EmployeRepository.class);
        var planning = mock(PlanningExceptionRepository.class);
        var employe = new Employe();
        employe.setId(12L);
        employe.setMatricule("EMP-12");
        employe.setStatut(StatutEmploye.ACTIF);
        LocalDate date = LocalDate.now().plusDays(1);
        when(employes.findById(12L)).thenReturn(Optional.of(employe));
        when(planning.findByEmployeIdAndDate(12L, date)).thenReturn(Optional.empty());
        when(planning.save(any())).thenAnswer(invocation -> {
            PlanningException exception = invocation.getArgument(0);
            exception.setId(7L);
            return exception;
        });
        var service = service(mock(RegimeTravailRepository.class), mock(RegimeJourRepository.class),
                mock(EmployeRegimeRepository.class), mock(EmployeSiteRepository.class), employes,
                mock(JourFerieRepository.class), planning);

        service.enregistrerException(null, 12L, date, PlanningException.TypeException.REPOS,
                LocalTime.of(8, 0), LocalTime.of(17, 0), "Repos exceptionnel");

        verify(planning).save(argThat(exception -> exception.getType() == PlanningException.TypeException.REPOS
                && exception.getHeureDebut() == null && exception.getHeureFin() == null
                && exception.getEmploye().equals(employe)));
    }

    @Test
    void refuseLaModificationDUnJourFeriePasseMemeSiSaDateEstDeplacee() {
        var holidays = mock(JourFerieRepository.class);
        var pastHoliday = new JourFerie();
        pastHoliday.setDate(LocalDate.now().minusDays(1));
        when(holidays.findById(9L)).thenReturn(Optional.of(pastHoliday));
        var service = service(mock(RegimeTravailRepository.class), mock(RegimeJourRepository.class),
                mock(EmployeRegimeRepository.class), mock(EmployeSiteRepository.class),
                mock(EmployeRepository.class), holidays, mock(PlanningExceptionRepository.class));

        assertThatThrownBy(() -> service.enregistrerJourFerie(9L, LocalDate.now().plusDays(1), "Férié"))
                .isInstanceOf(RegleMetierException.class)
                .hasMessage("Un jour férié passé ne peut pas être modifié");
        verify(holidays, never()).save(any());
    }

    @Test
    void refuseDeModifierUnRegimeDejaUtilisePourPreserverLesDonneesHistoriques() {
        var regimes = mock(RegimeTravailRepository.class);
        var affectations = mock(EmployeRegimeRepository.class);
        RegimeTravail regime = new RegimeTravail();
        regime.setId(4L);
        regime.setCode("STANDARD");
        regime.setLibelle("Standard");
        when(regimes.findById(4L)).thenReturn(Optional.of(regime));
        when(affectations.existsByRegimeIdAndDateDebutBefore(4L, LocalDate.now().plusDays(1)))
                .thenReturn(true);
        var service = service(regimes, mock(RegimeJourRepository.class), affectations,
                mock(EmployeSiteRepository.class), mock(EmployeRepository.class));

        assertThatThrownBy(() -> service.modifierRegime(4L, "STANDARD", "Standard modifié",
                BigDecimal.valueOf(8), BigDecimal.valueOf(40), 5, List.of(1, 2, 3, 4, 5),
                LocalTime.of(8, 0), LocalTime.of(17, 0), 60))
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining("préserver l'historique");
        verify(regimes, never()).save(any());
    }

    @Test
    void modifieUnSiteNonUtiliseEtJournaliseLesNouvellesCoordonnees() {
        var sites = mock(SiteTravailRepository.class);
        var employeSites = mock(EmployeSiteRepository.class);
        SiteTravail site = new SiteTravail();
        site.setId(6L);
        site.setNom("Ancien site");
        site.setLatitude(BigDecimal.ZERO);
        site.setLongitude(BigDecimal.ZERO);
        site.setRayonMetres(100);
        when(sites.findById(6L)).thenReturn(Optional.of(site));
        when(sites.findByNomIgnoreCase("Nouveau site")).thenReturn(Optional.empty());
        var service = new TempsAdministrationService(mock(AccessGuard.class), sites,
                mock(RegimeTravailRepository.class), mock(RegimeJourRepository.class),
                employeSites, mock(EmployeRegimeRepository.class), mock(EmployeRepository.class),
                mock(JournalService.class), mock(JourFerieRepository.class),
                mock(PlanningExceptionRepository.class));

        service.modifierSite(6L, "Nouveau site", BigDecimal.ONE, BigDecimal.TEN, 250);

        assertThat(site.getNom()).isEqualTo("Nouveau site");
        assertThat(site.getLatitude()).isEqualByComparingTo(BigDecimal.ONE);
        assertThat(site.getLongitude()).isEqualByComparingTo(BigDecimal.TEN);
        assertThat(site.getRayonMetres()).isEqualTo(250);
        verify(sites).save(site);
    }

    private TempsAdministrationService service(RegimeTravailRepository regimes,
                                                RegimeJourRepository jours,
                                                EmployeRegimeRepository employeRegimes,
                                                EmployeSiteRepository employeSites,
                                                EmployeRepository employes) {
        return service(regimes, jours, employeRegimes, employeSites, employes,
                mock(JourFerieRepository.class), mock(PlanningExceptionRepository.class));
    }

    private TempsAdministrationService service(RegimeTravailRepository regimes,
                                                RegimeJourRepository jours,
                                                EmployeRegimeRepository employeRegimes,
                                                EmployeSiteRepository employeSites,
                                                EmployeRepository employes,
                                                JourFerieRepository holidays,
                                                PlanningExceptionRepository planning) {
        return new TempsAdministrationService(mock(AccessGuard.class), mock(SiteTravailRepository.class),
                regimes, jours, employeSites, employeRegimes, employes, mock(JournalService.class),
                holidays, planning);
    }
}
