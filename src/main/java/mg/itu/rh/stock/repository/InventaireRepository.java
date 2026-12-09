package mg.itu.rh.stock.repository;

import mg.itu.rh.stock.model.Inventaire;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface InventaireRepository extends JpaRepository<Inventaire, Long>, JpaSpecificationExecutor<Inventaire> {

    List<Inventaire> findByStatut(Inventaire.StatutInventaire statut);
}
