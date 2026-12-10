package mg.itu.rh.fournisseur.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ProformaSaisieDto(String referenceFournisseur, LocalDate dateOffre,
                                LocalDate validiteJusquAu, Integer delaiLivraisonJ,
                                Integer delaiPaiementJ, String conditions,
                                List<LigneSaisie> lignes) {

    public record LigneSaisie(Long idDaLigne, Long idArticle, BigDecimal quantite,
                              BigDecimal prixUnitaire, BigDecimal tauxTva, BigDecimal qualiteNote) {}
}
