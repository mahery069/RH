package mg.itu.rh.conge.repository;

import mg.itu.rh.conge.model.DemandeConge;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface DemandeCongeRepository extends JpaRepository<DemandeConge, Long> {
    List<DemandeConge> findByEmployeId(Long employeId);
    List<DemandeConge> findByEmployeIdOrderByDateCreationDesc(Long employeId);
    List<DemandeConge> findByStatut(DemandeConge.Statut statut);
    List<DemandeConge> findByDateDebutBetween(LocalDate debut, LocalDate fin);
    List<DemandeConge> findByDateDebutBetweenAndStatutIn(LocalDate debut, LocalDate fin, List<DemandeConge.Statut> statuts);
    List<DemandeConge> findByEmployeIdAndTypeCongeIdAndStatutInOrderByDateCreationAsc(Long employeId, Long typeCongeId, List<DemandeConge.Statut> statuts);
}
