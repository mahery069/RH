package mg.itu.rh.fournisseur.dto;

import java.math.BigDecimal;

public record ParametresMoteur(int nbFournisseursMin, BigDecimal seuilEcartPrixPct,
                               int seuilEcartLivraisonJ, PoidsCriteres poidsDefaut) {}
