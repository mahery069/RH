package mg.itu.rh.finance.repository;

import mg.itu.rh.finance.model.ExceptionRapprochement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExceptionRapprochementRepository extends JpaRepository<ExceptionRapprochement, Long> {

    List<ExceptionRapprochement> findByIdFacture(Long idFacture);

    List<ExceptionRapprochement> findByIdLigneFacture(Long idLigneFacture);
}
