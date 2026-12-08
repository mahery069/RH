package mg.itu.rh.contrat.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.contrat.model.AlerteContrat;
import mg.itu.rh.contrat.model.Contrat;
import mg.itu.rh.contrat.model.StatutContrat;
import mg.itu.rh.contrat.repository.AlerteContratRepository;
import mg.itu.rh.contrat.repository.ContratRepository;
import mg.itu.rh.socle.NotificationService;
import mg.itu.rh.socle.ParametreService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AlerteFinContratService {

    private static final Logger log = LoggerFactory.getLogger(AlerteFinContratService.class);

    private final ContratRepository contratRepo;
    private final AlerteContratRepository alerteRepo;
    private final NotificationService notificationService;
    private final ParametreService parametreService;

    @Scheduled(cron = "0 0 8 * * ?")
    @Transactional
    public void verifierContratsExpirant() {
        log.info("Vérification des contrats expirant bientôt");

        int delaiAlerte = parametreService.getIntObligatoireAvecFallback(
                30,
                "ALERTE_FIN_CONTRAT_JOURS_30",
                "DELAI_ALERTE_FIN_CONTRAT_JOURS"
        );
        LocalDate aujourdhui = LocalDate.now();
        LocalDate dateLimite = aujourdhui.plusDays(delaiAlerte);

        List<Contrat> contrats = contratRepo.findContratsExpirantBientot(StatutContrat.SIGNE, aujourdhui, dateLimite);
        int nombreAlertes = 0;
        for (Contrat c : contrats) {
            if (creerAlerteSiNecessaire(c)) {
                nombreAlertes++;
            }
        }

        log.info("Vérification terminée : {} alertes créées", nombreAlertes);
    }

    private boolean creerAlerteSiNecessaire(Contrat contrat) {
        LocalDate dateFin = contrat.getDateFin();
        if (dateFin == null) {
            return false;
        }

        long joursRestants = ChronoUnit.DAYS.between(LocalDate.now(), dateFin);
        if (joursRestants < 0) {
            return false;
        }

        Set<Integer> joursAlerte = new HashSet<>(List.of(
                parametreService.getIntObligatoireAvecFallback(30, "ALERTE_FIN_CONTRAT_JOURS_30", "DELAI_ALERTE_FIN_CONTRAT_JOURS"),
                parametreService.getIntObligatoireAvecFallback(7, "ALERTE_FIN_CONTRAT_JOURS_7")
        ));
        if (!joursAlerte.contains((int) joursRestants)) {
            return false;
        }

        if (alerteRepo.existsByContratIdAndJoursRestants(contrat.getId(), (int) joursRestants)) {
            return false;
        }

        String message = String.format("Contrat %s expire dans %d jours (le %s)",
                contrat.getNumero(), joursRestants, dateFin);
        String lien = "/contrats/" + contrat.getId();

        notificationService.notifierRole("RH", message, lien);

        AlerteContrat alerte = new AlerteContrat();
        alerte.setContrat(contrat);
        alerte.setJoursRestants((int) joursRestants);
        alerte.setDateAlerte(LocalDate.now());
        alerte.setMessage(message);
        alerteRepo.save(alerte);
        return true;
    }
}
