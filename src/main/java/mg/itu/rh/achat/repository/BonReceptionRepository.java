package mg.itu.rh.achat.repository;

import mg.itu.rh.achat.model.BonReception;
import mg.itu.rh.achat.model.StatutReception;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface BonReceptionRepository extends JpaRepository<BonReception, Long>, JpaSpecificationExecutor<BonReception> {

    List<BonReception> findByStatut(StatutReception statut);

    List<BonReception> findByStatutIn(List<StatutReception> statuts);

    List<BonReception> findByBonCommandeId(Long idBC);
}
