package mg.itu.rh.fournisseur.service;

import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.fournisseur.dto.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;

/**
 * Règles du cours :
 *  1. écart de prix > seuil           -> le moins cher
 *  2. prix équivalents                -> livre le plus tôt
 *  3. prix et livraison équivalents   -> se paie le plus tard
 *  4. cas mixte (livraison et paiement en conflit) -> score pondéré, la DG tranche
 *
 * Hypothèse : "prix équivalents" = écart <= seuil par rapport au moins cher.
 * Si les prix du groupe équivalent sont strictement identiques, on applique 2 puis 3 ;
 * s'ils diffèrent légèrement, on cherche une offre meilleure à la fois en livraison
 * et en paiement, sinon c'est le cas mixte.
 */
public class MoteurProposition {

    private static final BigDecimal CENT = BigDecimal.valueOf(100);

    public Proposition proposer(List<OffreProforma> offres, ParametresMoteur p) {
        if (offres == null || offres.size() < p.nbFournisseursMin()) {
            throw new RegleMetierException("Au moins " + p.nbFournisseursMin()
                    + " offres sont nécessaires avant de proposer un fournisseur.");
        }
        BigDecimal min = offres.stream().map(OffreProforma::prixTotal).min(Comparator.naturalOrder()).orElseThrow();
        List<OffreProforma> eq = offres.stream()
                .filter(o -> ecartPct(o.prixTotal(), min).compareTo(p.seuilEcartPrixPct()) <= 0)
                .toList();

        OffreProforma retenue;
        ModeDecision mode;
        String explication;

        if (eq.size() == 1) {
            retenue = eq.get(0);
            mode = ModeDecision.PRIX;
            explication = "Règle 1 : écart de prix supérieur à " + p.seuilEcartPrixPct()
                    + " % avec les autres offres, le moins cher est proposé.";
        } else {
            int minLiv = eq.stream().mapToInt(OffreProforma::delaiLivraisonJ).min().orElse(0);
            int maxPay = eq.stream().mapToInt(OffreProforma::delaiPaiementJ).max().orElse(0);
            List<OffreProforma> rapides = eq.stream()
                    .filter(o -> o.delaiLivraisonJ() - minLiv <= p.seuilEcartLivraisonJ()).toList();
            boolean prixIdentiques = eq.stream().map(OffreProforma::prixTotal).distinct().count() == 1;

            if (prixIdentiques) {
                if (rapides.size() == 1) {
                    retenue = rapides.get(0);
                    mode = ModeDecision.LIVRAISON;
                    explication = "Règle 2 : prix identiques, livraison la plus rapide.";
                } else {
                    retenue = rapides.stream()
                            .max(Comparator.comparingInt(OffreProforma::delaiPaiementJ)).orElseThrow();
                    mode = ModeDecision.PAIEMENT;
                    explication = "Règle 3 : prix et livraison équivalents, paiement le plus tardif.";
                }
            } else {
                List<OffreProforma> communes = rapides.stream()
                        .filter(o -> o.delaiPaiementJ() == maxPay).toList();
                if (communes.isEmpty()) {
                    retenue = meilleurScore(eq, p.poidsDefaut());
                    mode = ModeDecision.SCORE;
                    explication = "Règle 4 : cas mixte (livraison et paiement en conflit), "
                            + "score pondéré. La Direction générale tranche.";
                } else {
                    retenue = communes.stream().min(Comparator.comparing(OffreProforma::prixTotal)).orElseThrow();
                    mode = rapides.size() == 1 ? ModeDecision.LIVRAISON : ModeDecision.PAIEMENT;
                    explication = "Prix équivalents : offre la plus rapide et la mieux payée à terme.";
                }
            }
        }

        List<ResultatOffre> classement = classer(offres, p.poidsDefaut(), retenue.idProforma());
        return new Proposition(retenue, mode, explication, mode == ModeDecision.SCORE, classement);
    }

    /** Classement par score pondéré (curseurs du simulateur, WOW 2). */
    public List<ResultatOffre> classer(List<OffreProforma> offres, PoidsCriteres poids) {
        OffreProforma top = meilleurScore(offres, poids);
        return classer(offres, poids, top.idProforma());
    }

    private List<ResultatOffre> classer(List<OffreProforma> offres, PoidsCriteres poids, Long idRecommande) {
        PoidsCriteres w = poids.normalise();
        BigDecimal min = offres.stream().map(OffreProforma::prixTotal).min(Comparator.naturalOrder()).orElseThrow();
        BigDecimal moyenne = offres.stream().map(OffreProforma::prixTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(offres.size()), 2, RoundingMode.HALF_UP);
        int minLiv = offres.stream().mapToInt(OffreProforma::delaiLivraisonJ).min().orElse(0);
        OffreProforma reco = offres.stream().filter(o -> o.idProforma().equals(idRecommande))
                .findFirst().orElseThrow();

        return offres.stream()
                .map(o -> new ResultatOffre(o, score(o, offres, w),
                        ecartPct(o.prixTotal(), moyenne),
                        o.prixTotal().subtract(min),
                        o.delaiLivraisonJ() - minLiv,
                        o.idProforma().equals(idRecommande),
                        phrase(o, reco)))
                .sorted(Comparator.comparing(ResultatOffre::recommande).reversed()
                        .thenComparing(Comparator.comparingDouble(ResultatOffre::score).reversed()))
                .toList();
    }

    private OffreProforma meilleurScore(List<OffreProforma> offres, PoidsCriteres poids) {
        PoidsCriteres w = poids.normalise();
        return offres.stream().max(Comparator.comparingDouble(o -> score(o, offres, w))).orElseThrow();
    }

    /** Score 0..100, normalisation min-max sur l'ensemble des offres comparées. */
    double score(OffreProforma o, List<OffreProforma> offres, PoidsCriteres w) {
        double s = w.prix() * normMin(o.prixTotal().doubleValue(),
                        offres.stream().mapToDouble(x -> x.prixTotal().doubleValue()).min().orElse(0),
                        offres.stream().mapToDouble(x -> x.prixTotal().doubleValue()).max().orElse(0))
                 + w.livraison() * normMin(o.delaiLivraisonJ(),
                        offres.stream().mapToInt(OffreProforma::delaiLivraisonJ).min().orElse(0),
                        offres.stream().mapToInt(OffreProforma::delaiLivraisonJ).max().orElse(0))
                 + w.paiement() * normMax(o.delaiPaiementJ(),
                        offres.stream().mapToInt(OffreProforma::delaiPaiementJ).min().orElse(0),
                        offres.stream().mapToInt(OffreProforma::delaiPaiementJ).max().orElse(0))
                 + w.qualite() * normMax(q(o),
                        offres.stream().mapToDouble(this::q).min().orElse(0),
                        offres.stream().mapToDouble(this::q).max().orElse(0));
        return Math.round(s * 10000.0) / 100.0;
    }

    private double q(OffreProforma o) { return o.qualite() == null ? 0 : o.qualite().doubleValue(); }
    private double normMin(double v, double min, double max) { return max == min ? 1 : (max - v) / (max - min); }
    private double normMax(double v, double min, double max) { return max == min ? 1 : (v - min) / (max - min); }

    private BigDecimal ecartPct(BigDecimal valeur, BigDecimal ref) {
        if (ref.signum() == 0) return BigDecimal.ZERO;
        return valeur.subtract(ref).multiply(CENT).divide(ref, 2, RoundingMode.HALF_UP);
    }

    /** Ex. : « Fournisseur B est 5 % moins cher (-50 000 Ar) mais livre 6 jours plus tard ». */
    String phrase(OffreProforma o, OffreProforma ref) {
        if (o.idProforma().equals(ref.idProforma())) return "Offre recommandée";
        BigDecimal diff = o.prixTotal().subtract(ref.prixTotal());
        BigDecimal pct = ecartPct(o.prixTotal(), ref.prixTotal()).abs();
        String prix = diff.signum() == 0 ? "au même prix"
                : pct + " % " + (diff.signum() < 0 ? "moins cher" : "plus cher")
                  + " (" + (diff.signum() > 0 ? "+" : "") + diff.stripTrailingZeros().toPlainString() + " Ar)";
        int dl = o.delaiLivraisonJ() - ref.delaiLivraisonJ();
        String liv = dl == 0 ? "livre en même temps"
                : "livre " + Math.abs(dl) + " jour(s) " + (dl > 0 ? "plus tard" : "plus tôt");
        return o.fournisseur() + " est " + prix + " et " + liv + " que l'offre recommandée";
    }
}
