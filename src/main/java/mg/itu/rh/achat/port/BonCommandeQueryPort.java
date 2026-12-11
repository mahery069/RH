package mg.itu.rh.achat.port;

import mg.itu.rh.achat.model.StatutBonCommande;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface BonCommandeQueryPort {

    Optional<BcVue> trouver(Long idBc);
    Optional<BcVue> trouverParReference(String reference);

    /** BC en version courante, au statut ENVOYE ou PARTIELLEMENT_RECU : ceux sur lesquels on peut réceptionner. */
    List<BcVue> receptionnables();

    /** Avenants (versions suivantes) d'un BC. */
    List<BcVue> avenants(Long idBc);

    record BcVue(Long id, String reference, int version, StatutBonCommande statut,
                 Long idFournisseur, String fournisseur, Long idProforma,
                 LocalDate dateLivraisonPrevue, Integer delaiPaiementJ, String conditions,
                 BigDecimal montantHt, BigDecimal montantTva, BigDecimal montantTtc,
                 Long idBcOrigine, String referenceAvenant,
                 List<LigneBcVue> lignes) {}

    record LigneBcVue(Long idLigne, Long idArticle, Long idDaLigne, String designation,
                      int quantite, BigDecimal prixUnitaire, BigDecimal tauxTva,
                      int quantiteRecue, int quantiteFacturee) {}
}
