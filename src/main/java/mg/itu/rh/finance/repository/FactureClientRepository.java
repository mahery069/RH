package mg.itu.rh.finance.repository;

import mg.itu.rh.finance.model.FactureClient;
import mg.itu.rh.finance.model.FactureClient.StatutFactureClient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface FactureClientRepository extends JpaRepository<FactureClient, Long> {

    Optional<FactureClient> findByNumero(String numero);

    List<FactureClient> findByIdClient(Long idClient);

    List<FactureClient> findByStatut(StatutFactureClient statut);

    @Query("SELECT f FROM FactureClient f WHERE f.dateEcheance BETWEEN :debut AND :fin AND f.statut IN ('EMISE', 'PARTIELLEMENT_PAYEE')")
    List<FactureClient> findFacturesAPayerDansPeriode(LocalDate debut, LocalDate fin);

    @Query("SELECT COALESCE(SUM(f.montantTtc - COALESCE(f.montantPaye, 0)), 0) FROM FactureClient f WHERE f.statut IN ('EMISE', 'PARTIELLEMENT_PAYEE')")
    Optional<java.math.BigDecimal> sumTotalAPayer();

    @Query("SELECT COALESCE(SUM(f.montantTtc - COALESCE(f.montantPaye, 0)), 0) FROM FactureClient f "
            + "WHERE f.dateEcheance = :date AND f.statut IN ('EMISE', 'PARTIELLEMENT_PAYEE')")
    java.math.BigDecimal sumResteAPayerParDateEcheance(@Param("date") LocalDate date);

    @Query("SELECT COALESCE(SUM(f.montantPaye), 0) FROM FactureClient f")
    java.math.BigDecimal sumTotalEncaisse();

    @Query("SELECT f FROM FactureClient f WHERE f.dateEcheance = :dateEcheance "
            + "AND f.statut IN :statuts")
    List<FactureClient> findFacturesEnRetard(@Param("dateEcheance") LocalDate dateEcheance,
                                              @Param("statuts") List<StatutFactureClient> statuts);
}
