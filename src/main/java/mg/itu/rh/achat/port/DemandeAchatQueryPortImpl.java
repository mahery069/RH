package mg.itu.rh.achat.port;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.achat.model.DemandeAchat;
import mg.itu.rh.achat.model.LigneDemandeAchat;
import mg.itu.rh.achat.model.StatutDemandeAchat;
import mg.itu.rh.achat.repository.DemandeAchatRepository;
import mg.itu.rh.fournisseur.port.DemandeAchatQueryPort;
import mg.itu.rh.socle.repository.CentreCoutRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/** Lit les vraies DA de M1. Une DA est « approuvée » au statut VALIDEE_DG (avant sa conversion en BC). */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "m2.stubs.enabled", havingValue = "false", matchIfMissing = true)
@Transactional(readOnly = true)
public class DemandeAchatQueryPortImpl implements DemandeAchatQueryPort {

    private final DemandeAchatRepository repo;
    private final CentreCoutRepository centreCoutRepo;

    @Override
    public Optional<DaApprouvee> trouverApprouvee(Long idDa) {
        return repo.findById(idDa)
                .filter(d -> d.getStatut() == StatutDemandeAchat.VALIDEE_DG)
                .map(this::vue);
    }

    @Override
    public List<DaApprouvee> listerApprouvees() {
        return repo.findByStatut(StatutDemandeAchat.VALIDEE_DG).stream().map(this::vue).toList();
    }

    private DaApprouvee vue(DemandeAchat d) {
        List<LigneDa> lignes = d.getLignes().stream()
                .map(this::ligne)
                .filter(l -> l.quantite().signum() > 0)          // rien à acheter si tout est dispatché
                .toList();
        return new DaApprouvee(d.getId(), d.getReference(), centreCout(d), lignes);
    }

    private LigneDa ligne(LigneDemandeAchat l) {
        int dispatchee = l.getQuantiteDispatchee() == null ? 0 : l.getQuantiteDispatchee();
        int aAcheter = l.getQuantite() - dispatchee;
        return new LigneDa(l.getId(), null /* pas d'idArticle côté DA */, l.getDesignation(),
                BigDecimal.valueOf(aAcheter));
    }

    private Long centreCout(DemandeAchat d) {
        if (d.getDepartement() == null) return null;
        return centreCoutRepo.findFirstByDepartementIdOrderById(d.getDepartement().getId())
                .map(cc -> cc.getId())
                .orElse(null);
    }
}
