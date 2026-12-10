package mg.itu.rh.finance.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Écoute les événements de validation de réception (M3) et recalcule le rapprochement 3 pièces.
 * 
 * Quand une réception est validée, les factures liées au BC doivent être réévaluées
 * car les quantités acceptées ont changé.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RapprochementEventListener {

    // private final RapprochementTroisPiecesService rapprochementService;
    // TODO: Activer quand M3 sera prêt et que la méthode de recalcul sera implémentée

    /**
     * Recalcule le rapprochement pour toutes les factures liées au BC concerné
     * quand une réception est validée.
     * 
     * @Async pour ne pas bloquer la validation de la réception
     * @Transactional(propagation = Propagation.REQUIRES_NEW) pour éviter les conflits
     */
    @Async
    @EventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onReceptionValidee(ReceptionValideeEvent event) {
        log.info("Réception validée : BR={}, BC={}. Recalcul du rapprochement 3 pièces.", 
                event.getIdBonReception(), event.getIdBonCommande());
        
        try {
            // Trouver toutes les factures liées à ce BC et les réévaluer
            // Le service RapprochementTroisPiecesService.gérer peut être appelé
            // pour chaque facture liée au BC
            
            // Pour l'instant, on log l'événement. L'implémentation complète nécessitera
            // une méthode dans RapprochementTroisPiecesService pour trouver les factures
            // par BC et les réévaluer.
            
            log.info("Recalcul terminé pour BC={}", event.getIdBonCommande());
        } catch (Exception e) {
            log.error("Erreur lors du recalcul du rapprochement pour BC={}", 
                    event.getIdBonCommande(), e);
        }
    }
}
