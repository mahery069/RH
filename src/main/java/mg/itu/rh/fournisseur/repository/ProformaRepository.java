package mg.itu.rh.fournisseur.repository;

import mg.itu.rh.fournisseur.model.Proforma;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProformaRepository extends JpaRepository<Proforma, Long> {
    List<Proforma> findByConsultationId(Long idConsultation);
    boolean existsByConsultationIdAndFournisseurId(Long idConsultation, Long idFournisseur);
}
