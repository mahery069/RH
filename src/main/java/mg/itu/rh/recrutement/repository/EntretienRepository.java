package mg.itu.rh.recrutement.repository;

import mg.itu.rh.recrutement.model.Entretien;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EntretienRepository extends JpaRepository<Entretien, Long> {
    List<Entretien> findByCandidatureIdOrderByDateEntretienAsc(Long idCandidature);
}
