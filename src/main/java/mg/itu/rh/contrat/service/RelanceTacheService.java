package mg.itu.rh.contrat.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.contrat.model.Onboarding;
import mg.itu.rh.contrat.model.OnboardingTache;
import mg.itu.rh.contrat.model.StatutOnboarding;
import mg.itu.rh.contrat.model.StatutTache;
import mg.itu.rh.contrat.repository.OnboardingRepository;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.NotificationService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RelanceTacheService {

    private final OnboardingRepository onboardingRepo;
    private final JournalService journal;
    private final NotificationService notifications;

    @Scheduled(cron = "0 0 9 * * ?") // Tous les jours à 9h
    @Transactional
    public void relancerTachesEnRetard() {
        LocalDate aujourdHui = LocalDate.now();
        List<Onboarding> onboardingsEnCours = onboardingRepo.findByStatut(StatutOnboarding.EN_COURS);

        for (Onboarding onboarding : onboardingsEnCours) {
            for (OnboardingTache tache : onboarding.getTaches()) {
                // Si la tâche est en retard (échéance dépassée et statut A_FAIRE ou EN_COURS)
                if (tache.getEcheance() != null
                        && tache.getEcheance().isBefore(aujourdHui)
                        && (tache.getStatut() == StatutTache.A_FAIRE || tache.getStatut() == StatutTache.EN_COURS)) {

                    // Notifier le responsable
                    String message = String.format("Tâche en retard : %s pour %s %s (échéance : %s)",
                            tache.getLibelle(),
                            onboarding.getEmploye().getPrenom(),
                            onboarding.getEmploye().getNom(),
                            tache.getEcheance());

                    if (tache.getIdResponsable() != null) {
                        notifications.notifier(tache.getIdResponsable().getId(), message,
                                "/onboardings/" + onboarding.getId());
                    } else if (tache.getResponsable() != null && !tache.getResponsable().isEmpty()) {
                        notifications.notifierRole("RH", message, "/onboardings/" + onboarding.getId());
                    }

                    journal.enregistrer("ONBOARDING_TACHE", tache.getId(), "RELANCE",
                            tache.getStatut().name(), tache.getStatut().name(),
                            "Relance automatique pour tâche en retard");
                }
            }
        }
    }
}
