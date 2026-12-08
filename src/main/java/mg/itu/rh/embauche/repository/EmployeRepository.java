package mg.itu.rh.embauche.repository;

import mg.itu.rh.embauche.model.Employe;
import mg.itu.rh.embauche.model.StatutEmployeEnum;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository("embaucheEmployeRepository")
public interface EmployeRepository extends JpaRepository<Employe, Long>, JpaSpecificationExecutor<Employe> {

    Optional<Employe> findByIdCandidat(Long idCandidat);

    long countByStatut(StatutEmployeEnum statut);
}
