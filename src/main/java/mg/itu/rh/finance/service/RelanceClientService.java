package mg.itu.rh.finance.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import mg.itu.rh.finance.model.FactureClient;
import mg.itu.rh.finance.model.FactureClient.StatutFactureClient;
import mg.itu.rh.finance.repository.FactureClientRepository;
import mg.itu.rh.socle.NotificationService;
import mg.itu.rh.socle.ParametreService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * Service de relance automatique des clients en retard de paiement.
 * Tâche planifiée exécutée quotidiennement à 8h00.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RelanceClientService {

    private final FactureClientRepository factureRepo;
    private final NotificationService notificationService;
    private final ParametreService parametreService;

    /**
     * Tâche planifiée exécutée tous les jours à 8h00.
     * Envoie des relances aux clients dont les factures sont en retard.
     * 
     * Cron expression: 0 0 8 * * * = tous les jours à 8h00
     */
    @Scheduled(cron = "0 0 8 * * *")
    @Transactional
    public void relancerClientsEnRetard() {
        log.info("Début de la relance automatique des clients en retard");

        // Récupérer les jours de relance depuis les paramètres (ex: 7, 15, 30)
        String joursRelanceStr = parametreService.getDecimal("RELANCE_CLIENT_J")
                .map(d -> d.toPlainString())
                .orElse("7,15,30");

        String[] jours = joursRelanceStr.split(",");
        LocalDate aujourdHui = LocalDate.now();

        for (String jourStr : jours) {
            try {
                int jour = Integer.parseInt(jourStr.trim());
                LocalDate dateRelance = aujourdHui.minusDays(jour);

                // Trouver les factures en retard (échéance dépassée et non soldées)
                List<StatutFactureClient> statuts = List.of(StatutFactureClient.EMISE, StatutFactureClient.PARTIELLEMENT_PAYEE);
                List<FactureClient> facturesEnRetard = factureRepo
                        .findFacturesEnRetard(dateRelance, statuts);

                for (FactureClient facture : facturesEnRetard) {
                    envoyerRelance(facture, jour);
                }

                log.info("{} factures relancées pour le seuil de {} jours", facturesEnRetard.size(), jour);
            } catch (NumberFormatException e) {
                log.error("Format invalide pour le paramètre RELANCE_CLIENT_J: {}", jourStr);
            }
        }

        log.info("Fin de la relance automatique des clients en retard");
    }

    private void envoyerRelance(FactureClient facture, int joursRetard) {
        String sujet = String.format("Relance : Facture %s en retard de %d jours", 
                facture.getNumero(), joursRetard);
        
        String message = String.format(
                "Bonjour,\n\n" +
                "Nous vous rappelons que la facture %s d'un montant de %s Ar est en retard de paiement depuis %d jours.\n" +
                "Date d'échéance : %s\n" +
                "Reste à payer : %s Ar\n\n" +
                "Nous vous remercions de procéder au règlement dans les plus brefs délais.\n\n" +
                "Cordialement,\n" +
                "Service Finance",
                facture.getNumero(),
                facture.getMontantTtc(),
                joursRetard,
                facture.getDateEcheance(),
                facture.getResteAPayer()
        );

        // Envoyer la notification (email)
        // Note: l'ID client sera remplacé par l'email réel quand le module client sera intégré
        notificationService.notifier(
                facture.getIdClient(),  // destinataire (sera remplacé par l'email)
                sujet,
                message
        );

        log.info("Relance envoyée pour la facture {} au client {}", facture.getNumero(), facture.getIdClient());
    }
}
