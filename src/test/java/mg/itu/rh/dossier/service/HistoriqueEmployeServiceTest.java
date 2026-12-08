package mg.itu.rh.dossier.service;

import mg.itu.rh.contrat.model.Employe;
import mg.itu.rh.contrat.model.StatutEmploye;
import mg.itu.rh.dossier.model.HistoriqueManagerEmploye;
import mg.itu.rh.dossier.model.HistoriqueStatutEmploye;
import mg.itu.rh.dossier.repository.HistoriqueManagerEmployeRepository;
import mg.itu.rh.dossier.repository.HistoriqueStatutEmployeRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class HistoriqueEmployeServiceTest {

    @Test
    void fermeLaPeriodeDeStatutAvantDOuvrirLaNouvelle() {
        var statutRepo = mock(HistoriqueStatutEmployeRepository.class);
        var managerRepo = mock(HistoriqueManagerEmployeRepository.class);
        Employe employe = new Employe();
        employe.setId(7L);
        HistoriqueStatutEmploye courant = new HistoriqueStatutEmploye();
        courant.setDateDebut(LocalDate.of(2026, 1, 1));
        courant.setStatut(StatutEmploye.ACTIF);
        when(statutRepo.findFirstByEmployeIdAndDateFinIsNullOrderByDateDebutDesc(7L))
                .thenReturn(Optional.of(courant));

        new HistoriqueEmployeService(statutRepo, managerRepo)
                .enregistrerStatut(employe, StatutEmploye.SORTI, LocalDate.of(2026, 2, 1));

        assertThat(courant.getDateFin()).isEqualTo(LocalDate.of(2026, 1, 31));
        verify(statutRepo).save(courant);
        verify(statutRepo).save(argThat(h -> h.getEmploye() == employe
                && h.getStatut() == StatutEmploye.SORTI
                && h.getDateDebut().equals(LocalDate.of(2026, 2, 1))));
    }

    @Test
    void remplaceLaValeurQuandLeChangementEstDansLaMemeJournee() {
        var statutRepo = mock(HistoriqueStatutEmployeRepository.class);
        var managerRepo = mock(HistoriqueManagerEmployeRepository.class);
        Employe employe = new Employe();
        employe.setId(7L);
        HistoriqueStatutEmploye courant = new HistoriqueStatutEmploye();
        courant.setDateDebut(LocalDate.of(2026, 2, 1));
        when(statutRepo.findFirstByEmployeIdAndDateFinIsNullOrderByDateDebutDesc(7L))
                .thenReturn(Optional.of(courant));

        new HistoriqueEmployeService(statutRepo, managerRepo)
                .enregistrerStatut(employe, StatutEmploye.ACTIF, LocalDate.of(2026, 2, 1));

        assertThat(courant.getStatut()).isEqualTo(StatutEmploye.ACTIF);
        assertThat(courant.getDateFin()).isNull();
        verify(statutRepo).save(courant);
        verify(statutRepo, times(1)).save(any(HistoriqueStatutEmploye.class));
    }

    @Test
    void conserveLaPeriodeDuManagerPrecedent() {
        var statutRepo = mock(HistoriqueStatutEmployeRepository.class);
        var managerRepo = mock(HistoriqueManagerEmployeRepository.class);
        Employe employe = new Employe();
        employe.setId(7L);
        Employe managerPrecedent = new Employe();
        Employe managerSuivant = new Employe();
        HistoriqueManagerEmploye courant = new HistoriqueManagerEmploye();
        courant.setDateDebut(LocalDate.of(2026, 1, 1));
        courant.setManager(managerPrecedent);
        when(managerRepo.findFirstByEmployeIdAndDateFinIsNullOrderByDateDebutDesc(7L))
                .thenReturn(Optional.of(courant));

        new HistoriqueEmployeService(statutRepo, managerRepo)
                .enregistrerManager(employe, managerSuivant, LocalDate.of(2026, 2, 1));

        assertThat(courant.getManager()).isSameAs(managerPrecedent);
        assertThat(courant.getDateFin()).isEqualTo(LocalDate.of(2026, 1, 31));
        verify(managerRepo).save(argThat(h -> h.getEmploye() == employe
                && h.getManager() == managerSuivant
                && h.getDateDebut().equals(LocalDate.of(2026, 2, 1))));
    }
}
