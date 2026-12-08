package mg.itu.rh.conge.repository;

import mg.itu.rh.conge.model.MouvementSolde;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.math.BigDecimal;

public interface MouvementSoldeRepository extends JpaRepository<MouvementSolde, Long> {
    boolean existsBySoldeIdAndTypeMouvementAndDateMouvement(
            Long soldeId, MouvementSolde.TypeMouvement type, LocalDate date);
    List<MouvementSolde> findBySoldeIdAndDateMouvementBetween(Long soldeId, LocalDate debut, LocalDate fin);
    List<MouvementSolde> findBySoldeIdAndDateMouvementLessThanEqualOrderByDateMouvementDescIdDesc(
            Long soldeId, LocalDate date);
    @Query("""
        select coalesce(sum(m.nombreJours), 0)
        from MouvementSolde m
        where m.solde.id = :soldeId and m.typeMouvement = :type
        """)
    BigDecimal sumNombreJoursBySoldeIdAndTypeMouvement(@Param("soldeId") Long soldeId,
                                                       @Param("type") MouvementSolde.TypeMouvement type);
}
