package mg.itu.rh.achat.port;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.achat.model.BonCommande;
import mg.itu.rh.achat.model.LigneBonCommande;
import mg.itu.rh.achat.model.StatutBonCommande;
import mg.itu.rh.achat.repository.BonCommandeRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BonCommandeQueryPortImpl implements BonCommandeQueryPort {

    private final BonCommandeRepository repo;

    @Override public Optional<BcVue> trouver(Long idBc) { return repo.findById(idBc).map(this::vue); }

    @Override public Optional<BcVue> trouverParReference(String reference) {
        return repo.findByReference(reference).map(this::vue);
    }

    @Override public List<BcVue> receptionnables() {
        return repo.findByStatutInAndVersionCouranteTrue(
                List.of(StatutBonCommande.ENVOYE, StatutBonCommande.PARTIELLEMENT_RECU))
                .stream().map(this::vue).toList();
    }

    @Override public List<BcVue> avenants(Long idBc) {
        return repo.findByIdBcOrigine(idBc).stream().map(this::vue).toList();
    }

    private BcVue vue(BonCommande b) {
        return new BcVue(b.getId(), b.getReference(), b.getVersion(), b.getStatut(),
                b.getFournisseur().getId(), b.getFournisseur().getRaisonSociale(), b.getIdProforma(),
                b.getDateLivraisonPrevie(), b.getDelaiPaiementJ(), b.getConditions(),
                b.getMontantHt(), b.getMontantTva(), b.getMontantTtc(),
                b.getIdBcOrigine(), b.getReferenceAvenant(),
                b.getLignes().stream().map(this::ligne).toList());
    }

    private LigneBcVue ligne(LigneBonCommande l) {
        return new LigneBcVue(l.getId(), l.getIdArticle(), l.getIdDaLigne(), l.getDesignation(),
                l.getQuantite(), l.getPrixUnitaire(), l.getTauxTva(),
                l.getQuantiteLivree() == null ? 0 : l.getQuantiteLivree(),
                l.getQuantiteFacturee() == null ? 0 : l.getQuantiteFacturee());
    }
}
