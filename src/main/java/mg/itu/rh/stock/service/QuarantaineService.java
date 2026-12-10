package mg.itu.rh.stock.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.stock.model.Article;
import mg.itu.rh.stock.model.MouvementStock;
import mg.itu.rh.stock.model.TypeMouvementStock;
import mg.itu.rh.stock.repository.ArticleRepository;
import mg.itu.rh.stock.repository.MouvementStockRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class QuarantaineService {

    private final MouvementStockRepository mouvementRepo;
    private final ArticleRepository articleRepo;

    @Transactional
    public void mettreEnQuarantaine(Long idArticle, Integer quantite, String motif) {
        Article article = articleRepo.findById(idArticle)
                .orElseThrow(() -> new IllegalArgumentException("Article non trouvé"));

        if (quantite <= 0) {
            throw new IllegalArgumentException("La quantité doit être positive");
        }

        Integer stockDisponible = article.getStockDisponible();
        if (quantite > stockDisponible) {
            throw new IllegalStateException("Quantité insuffisante en stock disponible");
        }

        // Créer un mouvement de sortie du stock disponible
        MouvementStock sortie = new MouvementStock();
        sortie.setArticle(article);
        sortie.setType(TypeMouvementStock.SORTIE);
        sortie.setQuantite(quantite);
        sortie.setDateMouvement(LocalDate.now());
        sortie.setDocumentSource("QUARANTAINE");
        sortie.setIdDocumentSource(null);
        sortie.setMotif("Mise en quarantaine : " + motif);
        mouvementRepo.save(sortie);

        // Créer un mouvement d'entrée en quarantaine
        MouvementStock entreeQuarantaine = new MouvementStock();
        entreeQuarantaine.setArticle(article);
        entreeQuarantaine.setType(TypeMouvementStock.TRANSFERT);
        entreeQuarantaine.setQuantite(quantite);
        entreeQuarantaine.setDateMouvement(LocalDate.now());
        entreeQuarantaine.setDocumentSource("QUARANTAINE");
        entreeQuarantaine.setIdDocumentSource(null);
        entreeQuarantaine.setMotif("Entrée en quarantaine : " + motif);
        mouvementRepo.save(entreeQuarantaine);

        // Mettre à jour les stocks de l'article
        article.setStockDisponible(stockDisponible - quantite);
        article.setStockQuarantaine(article.getStockQuarantaine() + quantite);
        articleRepo.save(article);
    }

    @Transactional
    public void libererQuarantaine(Long idArticle, Integer quantite, String motif) {
        Article article = articleRepo.findById(idArticle)
                .orElseThrow(() -> new IllegalArgumentException("Article non trouvé"));

        if (quantite <= 0) {
            throw new IllegalArgumentException("La quantité doit être positive");
        }

        Integer stockQuarantaine = article.getStockQuarantaine();
        if (quantite > stockQuarantaine) {
            throw new IllegalStateException("Quantité insuffisante en quarantaine");
        }

        // Créer un mouvement de sortie de quarantaine
        MouvementStock sortieQuarantaine = new MouvementStock();
        sortieQuarantaine.setArticle(article);
        sortieQuarantaine.setType(TypeMouvementStock.LIBERATION_QUARANTAINE);
        sortieQuarantaine.setQuantite(quantite);
        sortieQuarantaine.setDateMouvement(LocalDate.now());
        sortieQuarantaine.setDocumentSource("LIBERATION");
        sortieQuarantaine.setIdDocumentSource(null);
        sortieQuarantaine.setMotif("Libération de quarantaine : " + motif);
        mouvementRepo.save(sortieQuarantaine);

        // Créer un mouvement d'entrée dans le stock disponible
        MouvementStock entreeDisponible = new MouvementStock();
        entreeDisponible.setArticle(article);
        entreeDisponible.setType(TypeMouvementStock.ENTREE);
        entreeDisponible.setQuantite(quantite);
        entreeDisponible.setDateMouvement(LocalDate.now());
        entreeDisponible.setDocumentSource("LIBERATION");
        entreeDisponible.setIdDocumentSource(null);
        entreeDisponible.setMotif("Libération vers stock disponible : " + motif);
        mouvementRepo.save(entreeDisponible);

        // Mettre à jour les stocks de l'article
        article.setStockQuarantaine(stockQuarantaine - quantite);
        article.setStockDisponible(article.getStockDisponible() + quantite);
        articleRepo.save(article);
    }

    @Transactional
    public void libererUrgence(Long idArticle, Integer quantite, String motif) {
        Article article = articleRepo.findById(idArticle)
                .orElseThrow(() -> new IllegalArgumentException("Article non trouvé"));

        if (quantite <= 0) {
            throw new IllegalArgumentException("La quantité doit être positive");
        }

        Integer stockQuarantaine = article.getStockQuarantaine();
        if (quantite > stockQuarantaine) {
            throw new IllegalStateException("Quantité insuffisante en quarantaine");
        }

        // Libération d'urgence : même logique que libération normale mais avec motif spécifique
        libererQuarantaine(idArticle, quantite, "URGENCE : " + motif);
    }

    public Integer getStockQuarantaine(Long idArticle) {
        Article article = articleRepo.findById(idArticle)
                .orElseThrow(() -> new IllegalArgumentException("Article non trouvé"));
        return article.getStockQuarantaine();
    }
}
