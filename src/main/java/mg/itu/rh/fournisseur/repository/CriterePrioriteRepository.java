package mg.itu.rh.fournisseur.repository;

import mg.itu.rh.fournisseur.model.CriterePriorite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CriterePrioriteRepository extends JpaRepository<CriterePriorite, Long> {
    List<CriterePriorite> findByConsultationIdOrderByIdDesc(Long idConsultation);
}
