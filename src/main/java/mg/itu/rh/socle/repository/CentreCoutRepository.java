package mg.itu.rh.socle.repository;

import mg.itu.rh.socle.model.CentreCout;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CentreCoutRepository extends JpaRepository<CentreCout, Long> {
    boolean existsByCode(String code);
    Optional<CentreCout> findByCode(String code);
    Optional<CentreCout> findFirstByDepartementIdOrderById(Long idDepartement);
}
