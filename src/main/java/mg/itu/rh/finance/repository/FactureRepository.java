package mg.itu.rh.finance.repository;

import mg.itu.rh.finance.model.Facture;
import mg.itu.rh.finance.model.StatutFacture;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository("factureFinanceRepository")
public interface FactureRepository extends JpaRepository<Facture, Long>, JpaSpecificationExecutor<Facture> {

    List<Facture> findByStatut(StatutFacture statut);

    List<Facture> findByStatutIn(List<StatutFacture> statuts);

    List<Facture> findByDateEcheanceBetween(LocalDate debut, LocalDate fin);

    @Query("SELECT f FROM FactureFinance f WHERE f.statut IN ('VALIDEE', 'PARTIELLEMENT_PAYEE') "
            + "AND f.dateEcheance IS NOT NULL AND f.dateEcheance <= :jusqua ORDER BY f.dateEcheance")
    List<Facture> findAPayerAvant(@Param("jusqua") LocalDate jusqua);

    @Query("SELECT COALESCE(SUM(f.montantTtc - COALESCE(f.montantPaye, 0)), 0) FROM FactureFinance f "
            + "WHERE f.statut IN :statuts")
    java.math.BigDecimal sumMontantRestantByStatutIn(@Param("statuts") List<StatutFacture> statuts);

    @Query("SELECT COALESCE(SUM(f.montantTtc - COALESCE(f.montantPaye, 0)), 0) FROM FactureFinance f "
            + "WHERE f.dateEcheance = :date AND f.statut IN ('VALIDEE', 'PARTIELLEMENT_PAYEE')")
    java.math.BigDecimal sumResteAPayerParDateEcheance(@Param("date") LocalDate date);

    @Query("SELECT COALESCE(SUM(f.montantPaye), 0) FROM FactureFinance f")
    java.math.BigDecimal sumTotalPaye();
}
