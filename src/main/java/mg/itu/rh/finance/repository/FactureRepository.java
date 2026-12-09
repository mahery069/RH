package mg.itu.rh.finance.repository;

import mg.itu.rh.finance.model.Facture;
import mg.itu.rh.finance.model.StatutFacture;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;

public interface FactureRepository extends JpaRepository<Facture, Long>, JpaSpecificationExecutor<Facture> {

    List<Facture> findByStatut(StatutFacture statut);

    List<Facture> findByStatutIn(List<StatutFacture> statuts);

    List<Facture> findByDateEcheanceBetween(LocalDate debut, LocalDate fin);

    @Query("SELECT SUM(f.montantTtc - f.montantPaye) FROM FactureFinance f WHERE f.statut IN :statuts")
    java.math.BigDecimal sumMontantRestantByStatutIn(List<StatutFacture> statuts);
}
