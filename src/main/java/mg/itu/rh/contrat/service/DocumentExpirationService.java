package mg.itu.rh.contrat.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.contrat.model.DocumentEmploye;
import mg.itu.rh.contrat.model.DocumentEmploye.StatutDocumentEmploye;
import mg.itu.rh.contrat.repository.DocumentEmployeRepository;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.NotificationService;
import mg.itu.rh.socle.repository.UtilisateurRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DocumentExpirationService {

    private final DocumentEmployeRepository documentRepo;
    private final JournalService journal;
    private final NotificationService notifications;
    private final UtilisateurRepository utilisateurRepo;

    @Scheduled(cron = "0 0 8 * * ?") // Tous les jours à 8h
    @Transactional
    public void marquerDocumentsExpires() {
        LocalDate aujourdHui = LocalDate.now();

        // Trouver les documents expirés mais pas encore marqués comme EXPIRE
        List<DocumentEmploye> documentsExpires = documentRepo
                .findByDateExpirationBeforeAndStatutNot(aujourdHui, StatutDocumentEmploye.EXPIRE);

        for (DocumentEmploye document : documentsExpires) {
            if (document.getStatut() == StatutDocumentEmploye.VALIDE) {
                document.setStatut(StatutDocumentEmploye.EXPIRE);
                documentRepo.save(document);

                journal.enregistrer("DOCUMENT_EMPLOYE", document.getId(), "EXPIRER",
                        StatutDocumentEmploye.VALIDE.name(), StatutDocumentEmploye.EXPIRE.name(),
                        document.getEmploye().getMatricule());

                // Notifier la RH
                String message = String.format("Document expiré : %s pour %s %s",
                        document.getTypeDocument().getLibelle(),
                        document.getEmploye().getPrenom(),
                        document.getEmploye().getNom());
                notifications.notifierRole("RH", message, "/employes/" + document.getEmploye().getId() + "/documents");
            }
        }

        notifierDocumentsArenouveler(30, aujourdHui);
        notifierDocumentsArenouveler(7, aujourdHui);
    }

    private void notifierDocumentsArenouveler(int joursAvant, LocalDate aujourdHui) {
        LocalDate dateExpiration = aujourdHui.plusDays(joursAvant);
        for (DocumentEmploye document : documentRepo.findByDateExpirationAndStatut(
                dateExpiration, StatutDocumentEmploye.VALIDE)) {
            utilisateurRepo.findByIdEmploye(document.getEmploye().getId()).ifPresent(utilisateur ->
                    notifications.notifier(utilisateur.getId(),
                            "Le document « " + document.getTypeDocument().getLibelle()
                                    + " » expire dans " + joursAvant + " jours",
                            "/employes/" + document.getEmploye().getId() + "/documents"));
        }
    }
}
