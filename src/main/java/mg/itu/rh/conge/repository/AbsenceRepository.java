package mg.itu.rh.conge.repository;

import mg.itu.rh.conge.model.Absence;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface AbsenceRepository extends JpaRepository<Absence, Long> {
    List<Absence> findByEmployeIdAndDateDebutLessThanEqualAndDateFinGreaterThanEqual(Long employeId, LocalDate fin, LocalDate debut);
    List<Absence> findByEmployeIdOrderByDateDebutDesc(Long employeId);
    List<Absence> findByDateDebutBetween(LocalDate debut, LocalDate fin);
    List<Absence> findByNature(Absence.Nature nature);
    List<Absence> findByNatureAndStatutJustificatifAndDateDeclarationBefore(
            Absence.Nature nature, Absence.StatutJustificatif statut, LocalDate date);
    List<Absence> findByNatureAndStatutJustificatifInOrderByDateDeclarationDesc(
            Absence.Nature nature, List<Absence.StatutJustificatif> statuts);
    List<Absence> findByDemandeCongeId(Long demandeCongeId);
}
