package mg.itu.rh.contrat.repository;

import mg.itu.rh.contrat.model.Affectation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AffectationRepository extends JpaRepository<Affectation, Long> {

    List<Affectation> findByEmployeIdOrderByDateDebutDesc(Long employeId);

    List<Affectation> findByEmployeIdOrderByDateDebut(Long employeId);

    List<Affectation> findByPosteIdOrderByDateDebutDesc(Long posteId);

    @Query("SELECT a FROM Affectation a WHERE a.poste.id = :posteId AND " +
           "(:date BETWEEN a.dateDebut AND COALESCE(a.dateFin, :date))")
    List<Affectation> findAffectationsActivesPourPoste(Long posteId, LocalDate date);

    @Query("SELECT COUNT(a) FROM Affectation a WHERE a.poste.id = :posteId AND " +
           "(:date BETWEEN a.dateDebut AND COALESCE(a.dateFin, :date))")
    long countAffectationsActivesPourPoste(Long posteId, LocalDate date);

    @Query("SELECT a FROM Affectation a WHERE a.employe.id = :employeId AND " +
           "(:date BETWEEN a.dateDebut AND COALESCE(a.dateFin, :date))")
    List<Affectation> findAffectationsActivesPourEmploye(Long employeId, LocalDate date);
}
