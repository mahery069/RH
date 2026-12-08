package mg.itu.rh.conge.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.conge.model.Absence;
import mg.itu.rh.conge.model.DemandeConge;
import mg.itu.rh.conge.repository.AbsenceRepository;
import mg.itu.rh.conge.repository.DemandeCongeRepository;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.NotificationService;
import mg.itu.rh.socle.ParametreService;
import mg.itu.rh.socle.repository.UtilisateurRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Component
@RequiredArgsConstructor
public class CongesAutomatisationJob {
    private final CalculCongeService calculCongeService;
    private final AbsenceRepository absenceRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final ParametreService parametreService;
    private final JournalService journal;
    private final NotificationService notifications;
    private final DemandeCongeRepository demandeRepository;

    @Scheduled(cron = "0 10 0 1 * *")
    public void calculerAcquisitionDuMoisPrecedent() {
        YearMonth precedent = YearMonth.now().minusMonths(1);
        calculCongeService.acquisitionMensuelle(precedent.getYear(), precedent.getMonthValue());
    }

    @Scheduled(cron = "0 30 1 * * *")
    @Transactional
    public void convertirAbsencesSansJustificatifEnAbsencesInjustifiees() {
        int delaiJours = parametreService.getIntObligatoireAvecFallback(
                3, "DELAI_JUSTIFICATIF_MALADIE_JOURS");
        if (delaiJours < 1 || delaiJours > 30) {
            throw new IllegalStateException("DELAI_JUSTIFICATIF_MALADIE_JOURS doit être compris entre 1 et 30");
        }
        LocalDate dateLimite = LocalDate.now().minusDays(delaiJours);
        for (Absence absence : absenceRepository.findByNatureAndStatutJustificatifAndDateDeclarationBefore(
                Absence.Nature.MALADIE, Absence.StatutJustificatif.A_FOURNIR, dateLimite)) {
            Absence.Nature ancienneNature = absence.getNature();
            absence.setNature(Absence.Nature.ABSENCE_INJUSTIFIEE);
            absence.setStatutJustificatif(Absence.StatutJustificatif.NON_REQUIS);
            absenceRepository.save(absence);
            journal.enregistrer("ABSENCE", absence.getId(), "JUSTIFICATIF_EXPIRE",
                    ancienneNature.name(), Absence.Nature.ABSENCE_INJUSTIFIEE.name(),
                    "Justificatif maladie non transmis dans le délai de " + delaiJours + " jours");
            utilisateurRepository.findByIdEmploye(absence.getEmploye().getId())
                    .filter(u -> u.isActif())
                    .ifPresent(u -> notifications.notifier(u.getId(),
                            "L’absence maladie du " + absence.getDateDebut()
                                    + " est passée en absence injustifiée : justificatif non transmis à temps",
                            "/absences"));
            notifications.notifierRole("RH", "Justificatif maladie non transmis : absence passée en injustifiée",
                    "/absences/rh");
        }
    }

    @Scheduled(cron = "0 0 9 * * *")
    @Transactional
    public void relancerEtEscaladerDemandesEnAttente() {
        int delaiRelance = parametreService.getIntObligatoireAvecFallback(
                2, "DELAI_RELANCE_CONGE_JOURS");
        int delaiEscalade = parametreService.getIntObligatoireAvecFallback(
                5, "DELAI_ESCALADE_CONGE_JOURS");
        if (delaiRelance < 1 || delaiRelance > 30 || delaiEscalade < delaiRelance
                || delaiEscalade > 60) {
            throw new IllegalStateException("Les délais de relance et d’escalade des congés sont invalides");
        }

        for (DemandeConge demande : demandesEnAttente()) {
            if (demande.getDateCreation() == null) {
                continue;
            }
            long joursAttente = ChronoUnit.DAYS.between(demande.getDateCreation(), LocalDate.now());
            if (joursAttente < delaiRelance) {
                continue;
            }

            boolean validationManager = demande.getStatut() == DemandeConge.Statut.SOUMISE
                    && demande.getEmploye().getManagerEmployeId() != null;
            if (validationManager && demande.getDateRappelManager() == null) {
                notifierManagerOuRh(demande);
                demande.setDateRappelManager(LocalDateTime.now());
                demandeRepository.save(demande);
            } else if (!validationManager && demande.getDateRappelRh() == null) {
                notifications.notifierRole("RH", "Rappel : demande de congé en attente de validation",
                        "/conges/demandes/" + demande.getId());
                demande.setDateRappelRh(LocalDateTime.now());
                demandeRepository.save(demande);
            }

            if (validationManager && joursAttente >= delaiEscalade && demande.getDateEscaladeRh() == null) {
                notifications.notifierRole("RH", "Escalade : demande de congé en attente du manager depuis "
                        + joursAttente + " jours", "/conges/demandes/" + demande.getId());
                demande.setDateEscaladeRh(LocalDateTime.now());
                demandeRepository.save(demande);
            }
        }
    }

    private List<DemandeConge> demandesEnAttente() {
        return java.util.stream.Stream.concat(
                demandeRepository.findByStatut(DemandeConge.Statut.SOUMISE).stream(),
                demandeRepository.findByStatut(DemandeConge.Statut.VALIDEE_MANAGER).stream()).toList();
    }

    private void notifierManagerOuRh(DemandeConge demande) {
        Long managerEmployeId = demande.getEmploye().getManagerEmployeId();
        utilisateurRepository.findByIdEmploye(managerEmployeId)
                .filter(u -> u.isActif() && u.getRole() != null && "MANAGER".equals(u.getRole().getCode()))
                .ifPresentOrElse(
                        manager -> notifications.notifier(manager.getId(),
                                "Rappel : demande de congé en attente de votre validation",
                                "/conges/demandes/" + demande.getId()),
                        () -> notifications.notifierRole("RH",
                                "Demande de congé à traiter : le manager n’a pas de compte actif",
                                "/conges/demandes/" + demande.getId()));
    }
}
