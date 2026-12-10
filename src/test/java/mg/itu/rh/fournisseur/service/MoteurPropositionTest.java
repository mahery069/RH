package mg.itu.rh.fournisseur.service;

import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.fournisseur.dto.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MoteurPropositionTest {

    private final MoteurProposition moteur = new MoteurProposition();
    private final ParametresMoteur params = new ParametresMoteur(3, BigDecimal.ONE, 0,
            new PoidsCriteres(0.4, 0.3, 0.2, 0.1));

    private OffreProforma offre(long id, String nom, long prix, int liv, int pay) {
        return new OffreProforma(id, id, nom, BigDecimal.valueOf(prix), liv, pay, BigDecimal.valueOf(3));
    }

    @Test
    void moinsDeTroisOffres_refuse() {
        var offres = List.of(offre(1, "A", 100, 1, 0), offre(2, "B", 110, 2, 30));
        assertThrows(RegleMetierException.class, () -> moteur.proposer(offres, params));
    }

    @Test
    void ecartPrixSuperieurAuSeuil_moinsCherPropose() {
        var offres = List.of(offre(1, "A", 9500, 10, 0), offre(2, "B", 10000, 2, 60), offre(3, "C", 10200, 1, 60));
        Proposition r = moteur.proposer(offres, params);
        assertEquals(1L, r.retenue().idProforma());
        assertEquals(ModeDecision.PRIX, r.mode());
        assertFalse(r.arbitrageDgRequis());
    }

    @Test
    void prixIdentiques_departageParLivraison() {
        var offres = List.of(offre(1, "A", 10000, 5, 60), offre(2, "B", 10000, 2, 0), offre(3, "C", 15000, 1, 60));
        Proposition r = moteur.proposer(offres, params);
        assertEquals(2L, r.retenue().idProforma());
        assertEquals(ModeDecision.LIVRAISON, r.mode());
    }

    @Test
    void prixEtLivraisonIdentiques_departageParPaiementLePlusTardif() {
        var offres = List.of(offre(1, "A", 10000, 5, 0), offre(2, "B", 10000, 5, 60), offre(3, "C", 15000, 2, 60));
        Proposition r = moteur.proposer(offres, params);
        assertEquals(2L, r.retenue().idProforma());
        assertEquals(ModeDecision.PAIEMENT, r.mode());
    }

    @Test
    void casMixte_scorePondere_etArbitrageDg() {
        // A : 0,5 % moins cher, livre demain, paie comptant. B : plus cher, livre en 7 j, paie à 60 j.
        var offres = List.of(offre(1, "A", 100000, 1, 0), offre(2, "B", 100500, 7, 60), offre(3, "C", 130000, 3, 30));
        Proposition r = moteur.proposer(offres, params);
        assertEquals(ModeDecision.SCORE, r.mode());
        assertTrue(r.arbitrageDgRequis());
    }

    @Test
    void curseursDeLaDg_changentLaRecommandation() {
        var offres = List.of(offre(1, "A", 100000, 1, 0), offre(2, "B", 100500, 7, 60), offre(3, "C", 130000, 3, 30));
        var urgence = moteur.classer(offres, new PoidsCriteres(0.1, 0.8, 0.05, 0.05));
        var tresorerie = moteur.classer(offres, new PoidsCriteres(0.1, 0.05, 0.8, 0.05));
        assertEquals(1L, urgence.get(0).offre().idProforma());
        assertEquals(2L, tresorerie.get(0).offre().idProforma());
    }

    @Test
    void phraseDEcart_exempleDuCours() {
        var offres = List.of(offre(1, "Fournisseur A", 1000000, 1, 30), offre(2, "Fournisseur B", 950000, 7, 30),
                offre(3, "Fournisseur C", 1100000, 3, 30));
        var classement = moteur.classer(offres, new PoidsCriteres(0.1, 0.9, 0, 0));
        String phrase = classement.stream().filter(r -> r.offre().idProforma() == 2L)
                .findFirst().orElseThrow().phrase();
        assertTrue(phrase.contains("5.00 % moins cher"));
        assertTrue(phrase.contains("6 jour(s) plus tard"));
    }
}
