package mg.itu.rh.contrat.repository;

import mg.itu.rh.contrat.model.Employe;
import mg.itu.rh.contrat.model.StatutEmploye;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository("contratEmployeRepository")
public interface EmployeRepository extends JpaRepository<Employe, Long> {

    Optional<Employe> findByMatricule(String matricule);

    List<Employe> findByStatut(StatutEmploye statut);

    List<Employe> findByManagerEmployeId(Long managerEmployeId);

    boolean existsByMatricule(String matricule);
}
