package mg.itu.rh.stock.repository;

import mg.itu.rh.stock.model.Depot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DepotRepository extends JpaRepository<Depot, Long> {
    java.util.Optional<Depot> findByCode(String code);

    List<Depot> findByActifTrue();
}
