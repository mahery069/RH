package mg.itu.rh.reception.repository;

import mg.itu.rh.reception.model.BonReception;
import mg.itu.rh.reception.model.StatutBonReception;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface ReceptionBonReceptionRepository extends JpaRepository<BonReception, Long> {

    List<BonReception> findByIdBl(Long idBl);

    List<BonReception> findByIdBc(Long idBc);

    List<BonReception> findByIdDepot(Long idDepot);

    List<BonReception> findByStatut(StatutBonReception statut);

    Optional<BonReception> findByNumero(String numero);

    @Query("SELECT br FROM ReceptionBonReception br WHERE (:idBl IS NULL OR br.idBl = :idBl) " +
           "AND (:idBc IS NULL OR br.idBc = :idBc) " +
           "AND (:idDepot IS NULL OR br.idDepot = :idDepot) " +
           "AND (:statut IS NULL OR br.statut = :statut) " +
           "AND (:dateDebut IS NULL OR br.dateReception >= :dateDebut) " +
           "AND (:dateFin IS NULL OR br.dateReception <= :dateFin) " +
           "ORDER BY br.dateReception DESC, br.id DESC")
    Page<BonReception> findWithFiltres(
            @Param("idBl") Long idBl,
            @Param("idBc") Long idBc,
            @Param("idDepot") Long idDepot,
            @Param("statut") StatutBonReception statut,
            @Param("dateDebut") LocalDate dateDebut,
            @Param("dateFin") LocalDate dateFin,
            Pageable pageable);

    /** Quantité acceptée cumulée pour une ligne de BC (BR VALIDE seulement) */
    @Query("SELECT COALESCE(SUM(brl.qteAcceptee), 0) FROM BonReceptionLigne brl " +
           "JOIN ReceptionBonReception br ON br.id = brl.idBr " +
           "WHERE brl.idBcLigne = :idBcLigne AND br.statut = 'VALIDE'")
    BigDecimal quantiteAccepteeCumulee(@Param("idBcLigne") Long idBcLigne);

    /** Quantité retournée cumulée pour une ligne de BC */
    @Query("SELECT COALESCE(SUM(brl.quantite), 0) FROM BonRetourLigne brl " +
           "JOIN ReceptionBonRetour br ON br.id = brl.idBonRetour " +
           "WHERE brl.idBcLigne = :idBcLigne AND br.statut = 'VALIDE'")
    BigDecimal quantiteRetourneeCumulee(@Param("idBcLigne") Long idBcLigne);

    /** Surplus cumulé pour une ligne de BC */
    @Query("SELECT COALESCE(SUM(brl.qteSurplus), 0) FROM BonReceptionLigne brl " +
           "JOIN ReceptionBonReception br ON br.id = brl.idBr " +
           "WHERE brl.idBcLigne = :idBcLigne AND br.statut = 'VALIDE'")
    BigDecimal surplusCumule(@Param("idBcLigne") Long idBcLigne);
}