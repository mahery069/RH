package mg.itu.rh.finance.event;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * Événement déclenché quand une réception (BR) est validée par M3.
 * Le module M4 (Finance) écoute cet événement pour recalculer le rapprochement 3 pièces.
 * 
 * NOTE : Cet événement sera créé par M3 (Mahery).
 * Cette classe est définie ici pour que M4 puisse l'utiliser quand M3 sera prêt.
 */
@Getter
public class ReceptionValideeEvent extends ApplicationEvent {
    
    private final Long idBonReception;
    private final Long idBonCommande;
    
    public ReceptionValideeEvent(Object source, Long idBonReception, Long idBonCommande) {
        super(source);
        this.idBonReception = idBonReception;
        this.idBonCommande = idBonCommande;
    }
}
