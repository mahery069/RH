package mg.itu.rh.finance.repository;

import mg.itu.rh.finance.model.Paiement;
import mg.itu.rh.finance.model.StatutPaiement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.LocalDate;
import java.util.List;

public interface PaiementRepository extends JpaRepository<Paiement, Long>, JpaSpecificationExecutor<Paiement> {

    List<Paiement> findByStatut(StatutPaiement statut);

    List<Paiement> findByDatePaiementBetween(LocalDate debut, LocalDate fin);
}
