package mg.itu.rh.fournisseur.dto;

import java.math.BigDecimal;

public record OffreProforma(Long idProforma, Long idFournisseur, String fournisseur,
                            BigDecimal prixTotal, int delaiLivraisonJ, int delaiPaiementJ,
                            BigDecimal qualite) {}
