package mg.itu.rh.conge.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.conge.model.Absence;
import mg.itu.rh.conge.repository.AbsenceRepository;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.NotificationService;
import mg.itu.rh.socle.UtilisateurCourant;
import mg.itu.rh.socle.model.Utilisateur;
import mg.itu.rh.socle.model.TypeDocument;
import mg.itu.rh.socle.repository.UtilisateurRepository;
import mg.itu.rh.socle.service.DocumentService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class JustificatifAbsenceService {

    private final AbsenceRepository absenceRepo;
    private final UtilisateurRepository utilisateurRepo;
    private final UtilisateurCourant utilisateurCourant;
    private final AccessGuard guard;
    private final DocumentService documentService;
    private final JournalService journal;
    private final NotificationService notifications;

    @Transactional(readOnly = true)
    public java.util.List<Absence> justificatifsEnAttente() {
        guard.requireRole("RH", "ADMIN");
        return absenceRepo.findByNatureAndStatutJustificatifInOrderByDateDeclarationDesc(
                Absence.Nature.MALADIE,
                java.util.List.of(Absence.StatutJustificatif.A_FOURNIR,
                        Absence.StatutJustificatif.FOURNI, Absence.StatutJustificatif.REFUSE));
    }

    @Transactional
    public void deposer(Long absenceId, MultipartFile fichier) {
        guard.requireRole("EMPLOYE", "MANAGER");
        Long utilisateurId = utilisateurCourant.getId();
        if (utilisateurId == null) {
            throw new RegleMetierException("Utilisateur non authentifié");
        }
        var utilisateur = utilisateurRepo.findById(utilisateurId)
                .orElseThrow(() -> new RegleMetierException("Utilisateur introuvable"));
        Absence absence = absenceRepo.findById(absenceId)
                .orElseThrow(() -> new RegleMetierException("Absence introuvable"));
        if (utilisateur.getIdEmploye() == null
                || !utilisateur.getIdEmploye().equals(absence.getEmploye().getId())) {
            throw new RegleMetierException("Vous ne pouvez déposer un justificatif que pour votre absence");
        }
        if (absence.getNature() != Absence.Nature.MALADIE) {
            throw new RegleMetierException("Un justificatif maladie ne peut être déposé que pour une absence maladie");
        }
        if (absence.getStatutJustificatif() != Absence.StatutJustificatif.A_FOURNIR
                && absence.getStatutJustificatif() != Absence.StatutJustificatif.REFUSE) {
            throw new RegleMetierException("Cette absence n'attend pas de justificatif");
        }

        var document = documentService.deposer(fichier, TypeDocument.AUTRE, "ABSENCE", absenceId);
        absence.setDocument(document);
        absence.setStatutJustificatif(Absence.StatutJustificatif.FOURNI);
        absenceRepo.save(absence);
    }

    @Transactional
    public void traiter(Long absenceId, boolean valider) {
        guard.requireRole("RH", "ADMIN");
        Absence absence = absenceRepo.findById(absenceId)
                .orElseThrow(() -> new RegleMetierException("Absence introuvable"));
        if (absence.getNature() != Absence.Nature.MALADIE
                || absence.getStatutJustificatif() != Absence.StatutJustificatif.FOURNI
                || absence.getDocument() == null) {
            throw new RegleMetierException("Cette absence ne possède pas de justificatif à traiter");
        }
        Absence.StatutJustificatif ancien = absence.getStatutJustificatif();
        Absence.StatutJustificatif nouveau = valider
                ? Absence.StatutJustificatif.VALIDE : Absence.StatutJustificatif.REFUSE;
        absence.setStatutJustificatif(nouveau);
        absenceRepo.save(absence);
        journal.enregistrer("ABSENCE", absenceId, valider ? "VALIDER_JUSTIFICATIF" : "REFUSER_JUSTIFICATIF",
                ancien.name(), nouveau.name(), "Décision RH sur le justificatif maladie");
        employeUtilisateur(absence).ifPresent(utilisateur ->
                notifications.notifier(utilisateur.getId(),
                        valider ? "Votre justificatif d'absence maladie a été validé"
                                : "Votre justificatif d'absence maladie a été refusé; un nouveau document est requis",
                        "/absences"));
    }

    private java.util.Optional<Utilisateur> employeUtilisateur(Absence absence) {
        return utilisateurRepo.findByIdEmploye(absence.getEmploye().getId())
                .filter(Utilisateur::isActif);
    }
}
