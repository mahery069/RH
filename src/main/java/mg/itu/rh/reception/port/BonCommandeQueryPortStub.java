package mg.itu.rh.reception.port;

import mg.itu.rh.reception.model.BonCommandeDto;
import mg.itu.rh.reception.model.BonCommandeLigneDto;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Implémentation stub du port BonCommandeQueryPort pour développement/test.
 * À remplacer par l'implémentation réelle qui appellera le module M2 (Achat) via REST ou événement.
 */
@Component
public class BonCommandeQueryPortStub implements BonCommandeQueryPort {

    @Override
    public BonCommandeDto findById(Long idBc) {
        // TODO: Appeler le service M2 via REST client ou event-driven
        // Pour l'instant, retourne des données mockées
        if (idBc == null) return null;

        List<BonCommandeLigneDto> lignes = new ArrayList<>();
        lignes.add(new BonCommandeLigneDto(1L, 101L, "ART-001", "Farine T55", "KG",
                new BigDecimal("500.000"), BigDecimal.ZERO, new BigDecimal("500.000"), null, null));
        lignes.add(new BonCommandeLigneDto(2L, 102L, "ART-002", "Sucre blanc", "KG",
                new BigDecimal("200.000"), BigDecimal.ZERO, new BigDecimal("200.000"), null, null));
        lignes.add(new BonCommandeLigneDto(3L, 103L, "ART-003", "Beurre AOP", "KG",
                new BigDecimal("100.000"), BigDecimal.ZERO, new BigDecimal("100.000"), null, null));

        return new BonCommandeDto(
                idBc,
                "BC-2026-" + String.format("%04d", idBc),
                "Minoterie Androy",
                LocalDate.now().plusDays(2),
                "ENVOYE",
                new BigDecimal("125000.00"),
                lignes
        );
    }

    @Override
    public List<BonCommandeLigneDto> getLignesWithRestantes(Long idBc) {
        BonCommandeDto bc = findById(idBc);
        return bc != null ? bc.lignes() : List.of();
    }

    @Override
    public boolean aReliquat(Long idBc) {
        List<BonCommandeLigneDto> lignes = getLignesWithRestantes(idBc);
        return lignes.stream()
                .anyMatch(l -> l.qteRestante() != null && l.qteRestante().compareTo(BigDecimal.ZERO) > 0);
    }

    @Override
    public List<BonCommandeDto> getBcEnRetard() {
        // TODO: Requête réelle vers M2 pour les BC en retard
        // Critères: statut ENVOYE ou PARTIELLEMENT_RECU, dateLivraisonPrevue < today, RAL > 0
        List<BonCommandeDto> ret = new ArrayList<>();
        // Mock pour test
        ret.add(findById(1L));
        ret.add(findById(2L));
        return ret;
    }
}