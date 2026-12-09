package mg.itu.rh.reception.service;

import mg.itu.rh.reception.model.BonReceptionLigne;
import mg.itu.rh.reception.model.BonRetourLigne;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Service de gestion des mouvements de stock (Module 5 - Stock).
 * Interface côté réception pour créer les mouvements d'entrée/sortie sans dépendre du module stock.
 * L'implémentation réelle sera dans le module M5.
 */
@Service
public class MouvementStockService {

    /**
     * Crée un mouvement d'entrée (réception) pour une ligne de BR.
     * @param idArticle ID de l'article
     * @param idDepot ID du dépôt
     * @param qte Quantité reçue (acceptée + quarantaine)
     * @param lot Numéro de lot (optionnel)
     * @param datePeremption Date de péremption (optionnel)
     * @param referenceDoc Type de document source (BON_RECEPTION)
     * @param idDocSource ID du document source (BR)
     * @param idLigneSource ID de la ligne source
     * @return ID du mouvement créé
     */
    public Long creerMouvementEntree(Long idArticle, Long idDepot, BigDecimal qte,
                                     String lot, LocalDate datePeremption,
                                     String referenceDoc, Long idDocSource, Long idLigneSource) {
        // TODO: Implémentation réelle dans module M5 (appel REST ou event)
        // Doit créer un MouvementStock avec type ENTREE, mettre à jour StockDepot
        System.out.println("STUB MouvementStockService.creerMouvementEntree: article=" + idArticle
                + " depot=" + idDepot + " qte=" + qte + " lot=" + lot
                + " ref=" + referenceDoc + "/" + idDocSource + "/" + idLigneSource);
        return 1L; // Mock ID
    }

    /**
     * Crée un mouvement de sortie (retour fournisseur) pour une ligne de retour.
     * @param idArticle ID de l'article
     * @param idDepot ID du dépôt
     * @param qte Quantité retournée
     * @param lot Numéro de lot
     * @param referenceDoc Type de document source (BON_RETOUR)
     * @param idDocSource ID du document source (retour)
     * @param idLigneSource ID de la ligne source
     * @return ID du mouvement créé
     */
    public Long creerMouvementSortie(Long idArticle, Long idDepot, BigDecimal qte,
                                     String lot,
                                     String referenceDoc, Long idDocSource, Long idLigneSource) {
        // TODO: Implémentation réelle dans module M5
        // Doit créer un MouvementStock avec type SORTIE, vérifier stock dispo, mettre à jour StockDepot
        System.out.println("STUB MouvementStockService.creerMouvementSortie: article=" + idArticle
                + " depot=" + idDepot + " qte=" + qte + " lot=" + lot
                + " ref=" + referenceDoc + "/" + idDocSource + "/" + idLigneSource);
        return 1L; // Mock ID
    }

    /**
     * Crée un mouvement d'entrée pour surplus (réception quantité > commandée).
     * @param idArticle ID de l'article
     * @param idDepot ID du dépôt
     * @param qteSurplus Quantité en surplus
     * @param lot Numéro de lot
     * @param datePeremption Date de péremption
     * @param idBr ID du bon de réception
     * @param idBrLigne ID de la ligne de réception
     * @return ID du mouvement créé
     */
    public Long creerMouvementSurplus(Long idArticle, Long idDepot, BigDecimal qteSurplus,
                                      String lot, LocalDate datePeremption,
                                      Long idBr, Long idBrLigne) {
        // TODO: Implémentation réelle dans module M5
        // Mouvement type ENTREE avec motif SURPLUS
        System.out.println("STUB MouvementStockService.creerMouvementSurplus: article=" + idArticle
                + " depot=" + idDepot + " qteSurplus=" + qteSurplus
                + " lot=" + lot + " br=" + idBr + "/" + idBrLigne);
        return 1L; // Mock ID
    }

    /**
     * Vérifie la disponibilité du stock pour un retour.
     * @param idArticle ID de l'article
     * @param idDepot ID du dépôt
     * @param qte Quantité demandée
     * @param lot Numéro de lot (optionnel)
     * @return true si stock suffisant
     */
    public boolean verifierStockDisponible(Long idArticle, Long idDepot, BigDecimal qte, String lot) {
        // TODO: Implémentation réelle dans module M5
        System.out.println("STUB MouvementStockService.verifierStockDisponible: article=" + idArticle
                + " depot=" + idDepot + " qte=" + qte + " lot=" + lot);
        return true; // Mock
    }

    /**
     * Met à jour le stock après validation d'une réception (appelé par BonReceptionService).
     * Traite toutes les lignes du BR : entrées acceptées, quarantaine, surplus.
     * @param brLignes Lignes du bon de réception
     * @param idDepot ID du dépôt
     * @param idBr ID du bon de réception
     */
    public void traiterReceptionComplete(List<BonReceptionLigne> brLignes, Long idDepot, Long idBr) {
        // TODO: Implémentation réelle dans module M5
        // Pour chaque ligne:
        // - Si qteAcceptee > 0: creerMouvementEntree (type ENTREE, motif RECEPTION)
        // - Si qteQuarantaine > 0: creerMouvementEntree (type ENTREE, motif QUARANTAINE)
        // - Si qteSurplus > 0: creerMouvementSurplus
        System.out.println("STUB MouvementStockService.traiterReceptionComplete: br=" + idBr
                + " depot=" + idDepot + " nbLignes=" + brLignes.size());
    }

    /**
     * Met à jour le stock après validation d'un retour (appelé par BonReceptionService).
     * @param retourLignes Lignes du bon de retour
     * @param idDepot ID du dépôt
     * @param idRetour ID du bon de retour
     */
    public void traiterRetourComplete(List<BonRetourLigne> retourLignes, Long idDepot, Long idRetour) {
        // TODO: Implémentation réelle dans module M5
        // Pour chaque ligne: creerMouvementSortie (type SORTIE, motif RETOUR_FOURNISSEUR)
        System.out.println("STUB MouvementStockService.traiterRetourComplete: retour=" + idRetour
                + " depot=" + idDepot + " nbLignes=" + retourLignes.size());
    }
}