package mg.itu.rh.conge.repository;

import mg.itu.rh.conge.model.Remplacant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface RemplacantRepository extends JpaRepository<Remplacant, Long> {

    @Query("SELECT r FROM Remplacant r WHERE r.employeRemplacant.id = :employeId " +
           "AND r.dateDebut <= :dateFin AND r.dateFin >= :dateDebut " +
           "AND (r.accepte = true OR r.accepte IS NULL)")
    List<Remplacant> findRemplacementsForEmployeInPeriod(@Param("employeId") Long employeId,
                                                          @Param("dateDebut") LocalDate dateDebut,
                                                          @Param("dateFin") LocalDate dateFin);

    @Query("SELECT r FROM Remplacant r WHERE r.demandeConge.id = :demandeId")
    Optional<Remplacant> findByDemandeCongeId(@Param("demandeId") Long demandeId);

    @Query("SELECT r FROM Remplacant r WHERE r.employeRemplace.id = :employeId " +
           "AND r.dateDebut <= :dateFin AND r.dateFin >= :dateDebut")
    List<Remplacant> findRemplacantsForEmployeInPeriod(@Param("employeId") Long employeId,
                                                        @Param("dateDebut") LocalDate dateDebut,
                                                        @Param("dateFin") LocalDate dateFin);
}
