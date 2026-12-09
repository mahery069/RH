package mg.itu.rh.achat.repository;

import mg.itu.rh.achat.model.Facture;
import mg.itu.rh.achat.model.StatutFacture;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository("factureAchatRepository")
public interface FactureRepository extends JpaRepository<Facture, Long>, JpaSpecificationExecutor<Facture> {

    List<Facture> findByStatut(StatutFacture statut);

    List<Facture> findByStatutIn(List<StatutFacture> statuts);

    List<Facture> findByBonReceptionId(Long idBR);

    List<Facture> findByBonCommandeId(Long idBC);
}
