package mg.itu.rh.reception.service;

import mg.itu.rh.reception.port.ReceptionQueryPort;
import mg.itu.rh.reception.repository.BonReceptionLigneRepository;
import mg.itu.rh.reception.repository.ReceptionBonReceptionRepository;
import mg.itu.rh.reception.repository.BonRetourLigneRepository;
import mg.itu.rh.reception.repository.ReceptionBonRetourRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class ReceptionQueryPortImpl implements ReceptionQueryPort {

    private final ReceptionBonReceptionRepository bonReceptionRepo;
    private final BonReceptionLigneRepository bonReceptionLigneRepo;
    private final ReceptionBonRetourRepository bonRetourRepo;
    private final BonRetourLigneRepository bonRetourLigneRepo;

    public ReceptionQueryPortImpl(ReceptionBonReceptionRepository bonReceptionRepo,
                                   BonReceptionLigneRepository bonReceptionLigneRepo,
                                   ReceptionBonRetourRepository bonRetourRepo,
                                   BonRetourLigneRepository bonRetourLigneRepo) {
        this.bonReceptionRepo = bonReceptionRepo;
        this.bonReceptionLigneRepo = bonReceptionLigneRepo;
        this.bonRetourRepo = bonRetourRepo;
        this.bonRetourLigneRepo = bonRetourLigneRepo;
    }

    @Override
    public BigDecimal quantiteAcceptee(Long idBcLigne) {
        return bonReceptionRepo.quantiteAccepteeCumulee(idBcLigne);
    }

    @Override
    public BigDecimal quantiteRetournee(Long idBcLigne) {
        return bonReceptionRepo.quantiteRetourneeCumulee(idBcLigne);
    }

    @Override
    public BigDecimal reliquat(Long idBcLigne) {
        // RAL = Quantité commandée - Quantité acceptée cumulée
        // La quantité commandée vient de bon_commande_ligne (M2)
        // On délègue au service M2 via BonCommandeQueryPort ou on fait une requête native
        // Pour l'instant, on calcule via la vue SQL v_ral_par_ligne_bc
        // Ici on fait simple : on suppose qu'on a accès à la quantité commandée
        // TODO: injecter BonCommandeQueryPort pour récupérer qte_commandee
        BigDecimal qteAcceptee = quantiteAcceptee(idBcLigne);
        // Placeholder - à remplacer par l'appel réel à M2
        return BigDecimal.ZERO.subtract(qteAcceptee);
    }

    @Override
    public BigDecimal surplus(Long idBcLigne) {
        return bonReceptionRepo.surplusCumule(idBcLigne);
    }

    @Override
    public boolean aEteRecue(Long idBcLigne) {
        return quantiteAcceptee(idBcLigne).compareTo(BigDecimal.ZERO) > 0;
    }
}