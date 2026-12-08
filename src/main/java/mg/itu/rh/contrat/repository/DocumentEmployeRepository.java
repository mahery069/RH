package mg.itu.rh.contrat.repository;

import mg.itu.rh.contrat.model.DocumentEmploye;
import mg.itu.rh.contrat.model.DocumentEmploye.StatutDocumentEmploye;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DocumentEmployeRepository extends JpaRepository<DocumentEmploye, Long> {
    List<DocumentEmploye> findByEmployeId(Long employeId);
    List<DocumentEmploye> findByEmployeIdOrderByDateEmissionDesc(Long employeId);
    Optional<DocumentEmploye> findFirstByDocumentId(Long documentId);
    List<DocumentEmploye> findByStatut(StatutDocumentEmploye statut);
    List<DocumentEmploye> findByDateExpirationAndStatut(LocalDate date, StatutDocumentEmploye statut);
    List<DocumentEmploye> findByDateExpirationBeforeAndStatutNot(LocalDate date, StatutDocumentEmploye statut);
}
