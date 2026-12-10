package mg.itu.rh.fournisseur.dto;

import java.math.BigDecimal;

public record ResultatOffre(OffreProforma offre, double score, BigDecimal ecartPrixVsMoyennePct,
                            BigDecimal ecartPrixVsMoinsCherAr, int ecartLivraisonVsPlusRapideJ,
                            boolean recommande, String phrase) {}
