package mg.itu.rh.fournisseur.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.fournisseur.dto.*;
import mg.itu.rh.socle.ParametreService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MoteurPropositionService {

    private final ParametreService parametres;
    private final MoteurProposition moteur = new MoteurProposition();

    public ParametresMoteur parametres() {
        return new ParametresMoteur(
                parametres.getInt("NB_FOURNISSEURS_MIN", 3),
                parametres.getDecimal("SEUIL_ECART_PRIX_PCT").orElse(BigDecimal.ONE),
                parametres.getInt("SEUIL_ECART_LIVRAISON_J", 0),
                poidsDefaut());
    }

    public PoidsCriteres poidsDefaut() {
        return new PoidsCriteres(
                parametres.getDecimal("POIDS_DEFAUT_PRIX").orElse(BigDecimal.valueOf(0.4)).doubleValue(),
                parametres.getDecimal("POIDS_DEFAUT_LIVRAISON").orElse(BigDecimal.valueOf(0.3)).doubleValue(),
                parametres.getDecimal("POIDS_DEFAUT_PAIEMENT").orElse(BigDecimal.valueOf(0.2)).doubleValue(),
                parametres.getDecimal("POIDS_DEFAUT_QUALITE").orElse(BigDecimal.valueOf(0.1)).doubleValue());
    }

    public Proposition proposer(List<OffreProforma> offres) {
        return moteur.proposer(offres, parametres());
    }

    /** Exception « fournisseur unique » autorisée par la Finance : le minimum passe à 1. */
    public Proposition proposer(List<OffreProforma> offres, boolean fournisseurUniqueAutorise) {
        ParametresMoteur p = parametres();
        if (fournisseurUniqueAutorise) {
            p = new ParametresMoteur(1, p.seuilEcartPrixPct(), p.seuilEcartLivraisonJ(), p.poidsDefaut());
        }
        return moteur.proposer(offres, p);
    }

    /** Variante avec des poids de critères fournis (critere_priorite ou curseurs DG). */
    public Proposition proposer(List<OffreProforma> offres, boolean fournisseurUniqueAutorise, PoidsCriteres poids) {
        ParametresMoteur p = parametres();
        int min = fournisseurUniqueAutorise ? 1 : p.nbFournisseursMin();
        return moteur.proposer(offres, new ParametresMoteur(min, p.seuilEcartPrixPct(), p.seuilEcartLivraisonJ(), poids));
    }

    public List<ResultatOffre> classer(List<OffreProforma> offres, PoidsCriteres poids) {
        return moteur.classer(offres, poids);
    }
}
