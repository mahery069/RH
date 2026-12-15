package mg.itu.rh.achat.port;

import lombok.extern.slf4j.Slf4j;
import mg.itu.rh.achat.model.DemandeAchatV2;
import mg.itu.rh.achat.model.LigneDemandeAchatV2;
import mg.itu.rh.achat.repository.DemandeAchatV2Repository;
import mg.itu.rh.achat.repository.LigneDemandeAchatV2Repository;
import mg.itu.rh.socle.service.NumerotationService;
import mg.itu.rh.stock.port.DemandeAchatPort;
import mg.itu.rh.stock.repository.ArticleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Implémentation du port de création de DA automatique pour le module de stock.
 * Permet au module M5 (Stock) de créer des demandes d'achat via le module M1 (Achats).
 */
@Slf4j
@Component
public class DemandeAchatPortImpl implements DemandeAchatPort {

    @Autowired(required = false)
    private DemandeAchatV2Repository daRepo;

    @Autowired(required = false)
    private LigneDemandeAchatV2Repository ligneRepo;

    @Autowired(required = false)
    private NumerotationService numerotationService;

    @Autowired(required = false)
    private ArticleRepository articleRepository;

    @Override
    @Transactional
    public Long creerAutomatique(Long articleId, BigDecimal quantite) {
        try {
            if (daRepo == null || ligneRepo == null || numerotationService == null || articleRepository == null) {
                log.error("Dépendances non disponibles pour la création de DA automatique");
                return null;
            }

            // Récupérer l'article depuis le module de stock
            var articleOpt = articleRepository.findById(articleId);
            if (articleOpt.isEmpty()) {
                log.warn("Article {} introuvable pour la création de DA automatique", articleId);
                return null;
            }
            var article = articleOpt.get();

            // Créer la DA automatique
            DemandeAchatV2 da = new DemandeAchatV2();
            da.setNature(DemandeAchatV2.Nature.MATIERE_PREMIERE);
            da.setUrgence(DemandeAchatV2.Urgence.NORMALE);
            da.setDateSouhaitee(LocalDate.now().plusWeeks(2));
            da.setJustification("Réapprovisionnement automatique (alerte de rupture)");
            da.setReference(numerotationService.genererNumero("DA"));
            da.setStatut(DemandeAchatV2.Statut.BROUILLON);
            // Pas de centre de coût pour les DAs automatiques de matière première
            // Elles devront être complétées par l'acheteur

            // Créer la ligne
            LigneDemandeAchatV2 ligne = new LigneDemandeAchatV2();
            ligne.setIdArticle(articleId);
            ligne.setDescriptionLibre(article.getDesignation());
            ligne.setQuantite(quantite);
            // Prix estimé basé sur le prix de vente ou null si non défini
            ligne.setPrixEstime(article.getPrixVente() != null
                ? article.getPrixVente().multiply(new BigDecimal("0.7")) // Estimation 70% du prix de vente
                : null);

            // Sauvegarder la DA
            DemandeAchatV2 creee = daRepo.save(da);
            ligne.setIdDa(creee.getId());
            ligneRepo.save(ligne);

            log.info("DA automatique créée : {} pour article {} (quantité {})",
                creee.getReference(), article.getCode(), quantite);

            return creee.getId();
        } catch (Exception e) {
            log.error("Erreur lors de la création de DA automatique pour l'article {}", articleId, e);
            return null;
        }
    }
}
