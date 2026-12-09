package mg.itu.rh.finance.repository;

import mg.itu.rh.finance.model.LigneFacture;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LigneFactureRepository extends JpaRepository<LigneFacture, Long> {

    List<LigneFacture> findByFactureId(Long idFacture);
}
