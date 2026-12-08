package mg.itu.rh.conge.service;

import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.conge.model.Absence;
import mg.itu.rh.conge.repository.AbsenceRepository;
import mg.itu.rh.contrat.model.Employe;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.NotificationService;
import mg.itu.rh.socle.UtilisateurCourant;
import mg.itu.rh.socle.model.Document;
import mg.itu.rh.socle.model.TypeDocument;
import mg.itu.rh.socle.model.Utilisateur;
import mg.itu.rh.socle.repository.UtilisateurRepository;
import mg.itu.rh.socle.service.DocumentService;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class JustificatifAbsenceServiceTest {

    @Test
    void deposeLeDocumentEtMetAJourLeStatutDeLaPropreAbsenceMaladie() {
        var absences = mock(AbsenceRepository.class);
        var utilisateurs = mock(UtilisateurRepository.class);
        var current = mock(UtilisateurCourant.class);
        var documents = mock(DocumentService.class);
        var journal = mock(JournalService.class);
        var notifications = mock(NotificationService.class);
        var employe = new Employe();
        employe.setId(8L);
        var absence = new Absence();
        absence.setId(20L);
        absence.setEmploye(employe);
        absence.setNature(Absence.Nature.MALADIE);
        absence.setStatutJustificatif(Absence.StatutJustificatif.A_FOURNIR);
        var utilisateur = new Utilisateur();
        utilisateur.setId(5L);
        utilisateur.setIdEmploye(8L);
        var document = new Document();
        var fichier = new MockMultipartFile("fichier", "certificat.pdf", "application/pdf", new byte[]{1, 2, 3});

        when(current.getId()).thenReturn(5L);
        when(utilisateurs.findById(5L)).thenReturn(Optional.of(utilisateur));
        when(absences.findById(20L)).thenReturn(Optional.of(absence));
        when(documents.deposer(fichier, TypeDocument.AUTRE, "ABSENCE", 20L)).thenReturn(document);

        var service = new JustificatifAbsenceService(absences, utilisateurs, current,
                mock(AccessGuard.class), documents, journal, notifications);

        service.deposer(20L, fichier);

        assertThat(absence.getDocument()).isSameAs(document);
        assertThat(absence.getStatutJustificatif()).isEqualTo(Absence.StatutJustificatif.FOURNI);
        verify(absences).save(absence);
    }

    @Test
    void refuseLeDepotPourUneAbsenceQuiNappartientPasAUtilisateur() {
        var absences = mock(AbsenceRepository.class);
        var utilisateurs = mock(UtilisateurRepository.class);
        var current = mock(UtilisateurCourant.class);
        var documents = mock(DocumentService.class);
        var employe = new Employe();
        employe.setId(8L);
        var absence = new Absence();
        absence.setId(20L);
        absence.setEmploye(employe);
        absence.setNature(Absence.Nature.MALADIE);
        absence.setStatutJustificatif(Absence.StatutJustificatif.A_FOURNIR);
        var utilisateur = new Utilisateur();
        utilisateur.setIdEmploye(9L);
        var fichier = new MockMultipartFile("fichier", "certificat.pdf", "application/pdf", new byte[]{1});

        when(current.getId()).thenReturn(5L);
        when(utilisateurs.findById(5L)).thenReturn(Optional.of(utilisateur));
        when(absences.findById(20L)).thenReturn(Optional.of(absence));

        var service = new JustificatifAbsenceService(absences, utilisateurs, current,
                mock(AccessGuard.class), documents, mock(JournalService.class),
                mock(NotificationService.class));

        assertThatThrownBy(() -> service.deposer(20L, fichier))
                .isInstanceOf(RegleMetierException.class)
                .hasMessage("Vous ne pouvez déposer un justificatif que pour votre absence");
        verifyNoInteractions(documents);
        verify(absences, never()).save(any());
    }

    @Test
    void decisionRhValideLeJustificatifEtNotifieLeSalarie() {
        var absences = mock(AbsenceRepository.class);
        var utilisateurs = mock(UtilisateurRepository.class);
        var current = mock(UtilisateurCourant.class);
        var journal = mock(JournalService.class);
        var notifications = mock(NotificationService.class);
        var employe = new Employe();
        employe.setId(8L);
        var absence = new Absence();
        absence.setId(20L);
        absence.setEmploye(employe);
        absence.setNature(Absence.Nature.MALADIE);
        absence.setDocument(new Document());
        absence.setStatutJustificatif(Absence.StatutJustificatif.FOURNI);
        var utilisateur = new Utilisateur();
        utilisateur.setId(5L);
        utilisateur.setActif(true);

        when(absences.findById(20L)).thenReturn(Optional.of(absence));
        when(utilisateurs.findByIdEmploye(8L)).thenReturn(Optional.of(utilisateur));

        var service = new JustificatifAbsenceService(absences, utilisateurs, current,
                mock(AccessGuard.class), mock(DocumentService.class), journal, notifications);

        service.traiter(20L, true);

        assertThat(absence.getStatutJustificatif()).isEqualTo(Absence.StatutJustificatif.VALIDE);
        verify(journal).enregistrer("ABSENCE", 20L, "VALIDER_JUSTIFICATIF",
                "FOURNI", "VALIDE", "Décision RH sur le justificatif maladie");
        verify(notifications).notifier(5L, "Votre justificatif d'absence maladie a été validé", "/absences");
    }

    @Test
    void decisionRhRefuseUnJustificatifAbsent() {
        var absences = mock(AbsenceRepository.class);
        var absence = new Absence();
        absence.setId(20L);
        absence.setNature(Absence.Nature.MALADIE);
        absence.setStatutJustificatif(Absence.StatutJustificatif.A_FOURNIR);
        when(absences.findById(20L)).thenReturn(Optional.of(absence));

        var service = new JustificatifAbsenceService(absences, mock(UtilisateurRepository.class),
                mock(UtilisateurCourant.class), mock(AccessGuard.class), mock(DocumentService.class),
                mock(JournalService.class), mock(NotificationService.class));

        assertThatThrownBy(() -> service.traiter(20L, true))
                .isInstanceOf(RegleMetierException.class)
                .hasMessage("Cette absence ne possède pas de justificatif à traiter");
        verify(absences, never()).save(any());
    }
}
