package mg.itu.rh.contrat.service;

import mg.itu.rh.contrat.model.DocumentEmploye;
import mg.itu.rh.contrat.model.Employe;
import mg.itu.rh.contrat.model.TypeDocumentAdmin;
import mg.itu.rh.contrat.repository.DocumentEmployeRepository;
import mg.itu.rh.contrat.repository.EmployeRepository;
import mg.itu.rh.contrat.repository.TypeDocumentAdminRepository;
import mg.itu.rh.dossier.port.DossierAccessPort;
import mg.itu.rh.dossier.repository.AccesDossierLogRepository;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.NotificationService;
import mg.itu.rh.socle.UtilisateurCourant;
import mg.itu.rh.socle.model.Utilisateur;
import mg.itu.rh.socle.repository.UtilisateurRepository;
import mg.itu.rh.socle.service.DocumentService;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class DocumentAdministratifServiceTest {

    @Test
    void archiveLesAnciensDocumentsSeulementApresValidationRh() {
        DocumentEmployeRepository documents = mock(DocumentEmployeRepository.class);
        DocumentArchivageService archivage = mock(DocumentArchivageService.class);
        UtilisateurCourant courant = mock(UtilisateurCourant.class);
        UtilisateurRepository utilisateurs = mock(UtilisateurRepository.class);
        Utilisateur rh = new Utilisateur();
        rh.setId(5L);

        Employe employe = new Employe();
        employe.setId(8L);
        TypeDocumentAdmin type = new TypeDocumentAdmin();
        type.setId(11L);
        type.setConfidentiel(false);
        DocumentEmploye document = new DocumentEmploye();
        document.setId(20L);
        document.setEmploye(employe);
        document.setTypeDocument(type);
        document.setStatut(DocumentEmploye.StatutDocumentEmploye.EN_ATTENTE_VERIF);

        when(courant.getRole()).thenReturn("RH");
        when(courant.getId()).thenReturn(5L);
        when(utilisateurs.findById(5L)).thenReturn(Optional.of(rh));
        when(documents.findById(20L)).thenReturn(Optional.of(document));
        when(utilisateurs.findByIdEmploye(8L)).thenReturn(Optional.empty());

        DocumentAdministratifService service = new DocumentAdministratifService(documents,
                mock(TypeDocumentAdminRepository.class), mock(EmployeRepository.class),
                mock(DocumentService.class), archivage, mock(DossierAccessPort.class),
                mock(AccesDossierLogRepository.class), utilisateurs, courant,
                mock(JournalService.class), mock(NotificationService.class));

        service.valider(20L, false, "Document illisible");
        verify(archivage, never()).archiverAncienDocument(any(), any(), any());

        document.setStatut(DocumentEmploye.StatutDocumentEmploye.EN_ATTENTE_VERIF);
        service.valider(20L, true, null);
        verify(archivage).archiverAncienDocument(8L, 11L, 20L);
    }
}
