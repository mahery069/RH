package mg.itu.rh.besoin.repository;

import mg.itu.rh.besoin.model.Departement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface DepartementRepository extends JpaRepository<Departement, Long>, JpaSpecificationExecutor<Departement> {

    boolean existsByCode(String code);

    boolean existsByCodeAndIdNot(String code, Long id);

    boolean existsByParentIdAndActifTrue(Long parentId);

    List<Departement> findAllByOrderByNomAsc();

    List<Departement> findByActifTrueOrderByNomAsc();

    Departement findByCode(String code);
}
