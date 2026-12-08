package mg.itu.rh.conge.service;

import mg.itu.rh.conge.model.Absence;
import mg.itu.rh.conge.model.DemandeConge;
import mg.itu.rh.conge.repository.AbsenceRepository;
import mg.itu.rh.conge.repository.DemandeCongeRepository;
import mg.itu.rh.contrat.model.Employe;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.NotificationService;
import mg.itu.rh.socle.ParametreService;
import mg.itu.rh.socle.model.Role;
import mg.itu.rh.socle.model.Utilisateur;
import mg.itu.rh.socle.repository.UtilisateurRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CongesAutomatisationJobTest {

    @Test
    void convertitEtJournaliseUneAbsenceSansJustificatifApresLeDelai() {
        var calcul = mock(CalculCongeService.class);
        var absences = mock(AbsenceRepository.class);
        var utilisateurs = mock(UtilisateurRepository.class);
        var parametres = mock(ParametreService.class);
        var journal = mock(JournalService.class);
        var notifications = mock(NotificationService.class);
        var employe = new Employe();
        employe.setId(8L);
        var absence = new Absence();
        absence.setId(20L);
        absence.setEmploye(employe);
        absence.setNature(Absence.Nature.MALADIE);
        absence.setDateDebut(LocalDate.now().minusDays(8));
        absence.setDateDeclaration(LocalDate.now().minusDays(5));
        absence.setStatutJustificatif(Absence.StatutJustificatif.A_FOURNIR);
        var compte = new Utilisateur();
        compte.setId(5L);
        compte.setActif(true);

        when(parametres.getIntObligatoireAvecFallback(3, "DELAI_JUSTIFICATIF_MALADIE_JOURS"))
                .thenReturn(3);
        when(absences.findByNatureAndStatutJustificatifAndDateDeclarationBefore(
                eq(Absence.Nature.MALADIE), eq(Absence.StatutJustificatif.A_FOURNIR),
                any(LocalDate.class))).thenReturn(List.of(absence));
        when(utilisateurs.findByIdEmploye(8L)).thenReturn(Optional.of(compte));

        new CongesAutomatisationJob(calcul, absences, utilisateurs, parametres, journal, notifications,
                mock(DemandeCongeRepository.class))
                .convertirAbsencesSansJustificatifEnAbsencesInjustifiees();

        assertThat(absence.getNature()).isEqualTo(Absence.Nature.ABSENCE_INJUSTIFIEE);
        assertThat(absence.getStatutJustificatif()).isEqualTo(Absence.StatutJustificatif.NON_REQUIS);
        verify(journal).enregistrer("ABSENCE", 20L, "JUSTIFICATIF_EXPIRE", "MALADIE",
                "ABSENCE_INJUSTIFIEE", "Justificatif maladie non transmis dans le délai de 3 jours");
        verify(notifications).notifier(5L,
                "L’absence maladie du " + absence.getDateDebut()
                        + " est passée en absence injustifiée : justificatif non transmis à temps",
                "/absences");
        verify(notifications).notifierRole("RH",
                "Justificatif maladie non transmis : absence passée en injustifiée", "/absences/rh");
    }

    @Test
    void relanceLeManagerPuisEscaladeUneSeuleFoisVersRh() {
        var calcul = mock(CalculCongeService.class);
        var absences = mock(AbsenceRepository.class);
        var utilisateurs = mock(UtilisateurRepository.class);
        var parametres = mock(ParametreService.class);
        var journal = mock(JournalService.class);
        var notifications = mock(NotificationService.class);
        var demandes = mock(DemandeCongeRepository.class);
        var employe = new Employe();
        employe.setId(8L);
        employe.setManagerEmployeId(10L);
        var demande = new DemandeConge();
        demande.setId(20L);
        demande.setEmploye(employe);
        demande.setStatut(DemandeConge.Statut.SOUMISE);
        demande.setDateCreation(LocalDate.now().minusDays(6));
        var role = new Role();
        role.setCode("MANAGER");
        var manager = new Utilisateur();
        manager.setId(5L);
        manager.setActif(true);
        manager.setRole(role);

        when(parametres.getIntObligatoireAvecFallback(2, "DELAI_RELANCE_CONGE_JOURS"))
                .thenReturn(2);
        when(parametres.getIntObligatoireAvecFallback(5, "DELAI_ESCALADE_CONGE_JOURS"))
                .thenReturn(5);
        when(demandes.findByStatut(DemandeConge.Statut.SOUMISE)).thenReturn(List.of(demande));
        when(demandes.findByStatut(DemandeConge.Statut.VALIDEE_MANAGER)).thenReturn(List.of());
        when(utilisateurs.findByIdEmploye(10L)).thenReturn(Optional.of(manager));

        var job = new CongesAutomatisationJob(calcul, absences, utilisateurs, parametres,
                journal, notifications, demandes);
        job.relancerEtEscaladerDemandesEnAttente();
        job.relancerEtEscaladerDemandesEnAttente();

        assertThat(demande.getDateRappelManager()).isNotNull();
        assertThat(demande.getDateEscaladeRh()).isNotNull();
        verify(notifications, times(1)).notifier(eq(5L),
                eq("Rappel : demande de congé en attente de votre validation"), anyString());
        verify(notifications, times(1)).notifierRole(eq("RH"),
                contains("Escalade : demande de congé"), anyString());
        verify(demandes, times(2)).save(demande);
    }
}
