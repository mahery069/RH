package mg.itu.rh.finance.repository;

import mg.itu.rh.finance.model.Paiement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PaiementRepository extends JpaRepository<Paiement, Long> {

    Optional<Paiement> findByReference(String reference);

    List<Paiement> findByFactureId(Long idFacture);
}
