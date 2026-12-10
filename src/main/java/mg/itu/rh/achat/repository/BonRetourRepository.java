package mg.itu.rh.achat.repository;

import mg.itu.rh.achat.model.BonRetour;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BonRetourRepository extends JpaRepository<BonRetour, Long>, JpaSpecificationExecutor<BonRetour> {

    List<BonRetour> findByBonReceptionId(Long idBR);
}
