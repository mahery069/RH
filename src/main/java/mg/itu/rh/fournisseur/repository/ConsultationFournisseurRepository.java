package mg.itu.rh.fournisseur.repository;

import mg.itu.rh.fournisseur.model.ConsultationFournisseur;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ConsultationFournisseurRepository extends JpaRepository<ConsultationFournisseur, Long> {
    List<ConsultationFournisseur> findByConsultationId(Long idConsultation);
    Optional<ConsultationFournisseur> findByConsultationIdAndFournisseurId(Long idConsultation, Long idFournisseur);
}
