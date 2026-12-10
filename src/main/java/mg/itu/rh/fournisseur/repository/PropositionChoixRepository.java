package mg.itu.rh.fournisseur.repository;

import mg.itu.rh.fournisseur.model.*;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface PropositionChoixRepository extends JpaRepository<PropositionChoix, Long> {
    List<PropositionChoix> findByConsultationIdOrderByIdDesc(Long idConsultation);
    boolean existsByConsultationIdAndStatutIn(Long idConsultation, Collection<StatutProposition> statuts);
}
