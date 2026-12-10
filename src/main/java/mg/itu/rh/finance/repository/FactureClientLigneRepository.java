package mg.itu.rh.finance.repository;

import mg.itu.rh.finance.model.FactureClientLigne;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FactureClientLigneRepository extends JpaRepository<FactureClientLigne, Long> {

    List<FactureClientLigne> findByIdFactureClient(Long idFactureClient);
}
