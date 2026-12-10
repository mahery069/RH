package mg.itu.rh.achat.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.achat.model.BonReception;
import mg.itu.rh.achat.model.LigneBonReception;
import mg.itu.rh.achat.model.StatutReception;
import mg.itu.rh.achat.repository.BonReceptionRepository;
import mg.itu.rh.stock.model.Article;
import mg.itu.rh.stock.model.MouvementStock;
import mg.itu.rh.stock.model.TypeMouvementStock;
import mg.itu.rh.stock.repository.ArticleRepository;
import mg.itu.rh.stock.repository.MouvementStockRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Service("receptionStockService")
@RequiredArgsConstructor
public class ReceptionStockService {

    private final MouvementStockRepository mouvementRepo;
    private final ArticleRepository articleRepo;
    private final BonReceptionRepository brRepo;

    @Transactional
    public void mettreAJourStockDepuisBR(Long idBR) {
        BonReception br = brRepo.findById(idBR)
                .orElseThrow(() -> new IllegalArgumentException("Bon de réception non trouvé"));

        if (br.getStatut() != StatutReception.RECEPTION_COMPLETE && 
            br.getStatut() != StatutReception.RECEPTION_PARTIELLE) {
            throw new IllegalStateException("Le BR doit être réceptionné pour mettre à jour le stock");
        }

        // Créer des mouvements de stock pour chaque ligne conforme
        for (LigneBonReception ligneBR : br.getLignes()) {
            if (ligneBR.isEstConforme() && ligneBR.getQuantiteConforme() > 0) {
                // Trouver ou créer l'article
                Article article = trouverOuCreerArticle(ligneBR.getDesignation());
                
                // Créer le mouvement de stock
                MouvementStock mouvement = new MouvementStock();
                mouvement.setArticle(article);
                mouvement.setType(TypeMouvementStock.ENTREE);
                mouvement.setQuantite(ligneBR.getQuantiteConforme());
                mouvement.setDateMouvement(LocalDate.now());
                mouvement.setDocumentSource("BR");
                mouvement.setIdDocumentSource(br.getId());
                mouvement.setMotif("Réception BR " + br.getReference());
                
                mouvementRepo.save(mouvement);
            }
        }
    }

    private Article trouverOuCreerArticle(String designation) {
        Article article = articleRepo.findByDesignation(designation);
        if (article == null) {
            article = new Article();
            article.setCode("ART-" + System.currentTimeMillis()); // Code temporaire
            article.setDesignation(designation);
            article.setUnite("U"); // Unité par défaut
            article.setEstMatierePremiere(false);
            article = articleRepo.save(article);
        }
        return article;
    }

    public Integer getStockDisponible(Long idArticle) {
        Integer entrees = mouvementRepo.sumQuantiteByArticleAndType(idArticle, TypeMouvementStock.ENTREE);
        Integer sorties = mouvementRepo.sumQuantiteByArticleAndType(idArticle, TypeMouvementStock.SORTIE);
        
        entrees = entrees != null ? entrees : 0;
        sorties = sorties != null ? sorties : 0;
        
        return entrees - sorties;
    }
}
