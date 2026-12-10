package mg.itu.rh.achat.repository;

import mg.itu.rh.achat.model.BonCommande;
import mg.itu.rh.achat.model.StatutBonCommande;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface BonCommandeRepository extends JpaRepository<BonCommande, Long>, JpaSpecificationExecutor<BonCommande> {

    List<BonCommande> findByStatut(StatutBonCommande statut);

    List<BonCommande> findByStatutIn(List<StatutBonCommande> statuts);

    List<BonCommande> findByDemandeAchatId(Long idDemande);
}
