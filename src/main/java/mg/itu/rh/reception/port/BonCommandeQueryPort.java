package mg.itu.rh.reception.port;

import mg.itu.rh.reception.model.BonCommandeLigneDto;
import mg.itu.rh.reception.model.BonCommandeDto;

import java.util.List;

/**
 * Port de consultation des bons de commande (Module 2 - Achat).
 * Interface côté réception pour récupérer les données BC sans dépendre du module achat.
 */
public interface BonCommandeQueryPort {

    /**
     * Récupère un bon de commande avec ses lignes pour la réception mobile.
     * @param idBc ID du bon de commande
     * @return BC avec lignes, ou null si introuvable
     */
    BonCommandeDto findById(Long idBc);

    /**
     * Récupère les lignes d'un BC avec les quantités restantes à recevoir.
     * @param idBc ID du bon de commande
     * @return Liste des lignes avec qteRestante = qteCommandee - qteRecue
     */
    List<BonCommandeLigneDto> getLignesWithRestantes(Long idBc);

    /**
     * Vérifie si un BC a encore du reliquat à recevoir.
     * @param idBc ID du bon de commande
     * @return true si RAL > 0
     */
    boolean aReliquat(Long idBc);

    /**
     * Récupère les BC en retard (statut ENVOYE ou PARTIELLEMENT_RECU, date prévue dépassée, RAL > 0).
     * @return Liste des BC en retard pour alertes
     */
    List<BonCommandeDto> getBcEnRetard();
}