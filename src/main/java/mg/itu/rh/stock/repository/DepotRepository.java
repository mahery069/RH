package mg.itu.rh.stock.repository;

import mg.itu.rh.stock.model.Depot;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DepotRepository extends JpaRepository<Depot, Long> {
    Depot findByCode(String code);
}
