package mg.itu.rh.socle.repository;

import mg.itu.rh.socle.model.Budget;
import mg.itu.rh.socle.model.CentreCout;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Year;
import java.util.Optional;

@Repository
public interface BudgetRepository extends JpaRepository<Budget, Long> {
    Optional<Budget> findByCentreCoutAndAnnee(CentreCout centreCout, Year annee);
    Optional<Budget> findByCentreCoutIdAndAnnee(Long idCentreCout, Integer annee);
    boolean existsByCentreCoutAndAnnee(CentreCout centreCout, Year annee);
}
