package mg.itu.rh.contrat.repository;

import mg.itu.rh.contrat.model.Contrat;
import mg.itu.rh.contrat.model.StatutContrat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ContratRepository extends JpaRepository<Contrat, Long> {

    List<Contrat> findByEmployeIdOrderByDateDebutDesc(Long employeId);

    List<Contrat> findByEmployeIdOrderByDateDebut(Long employeId);

    Optional<Contrat> findFirstByEmployeIdOrderByDateDebutDesc(Long employeId);

    List<Contrat> findByStatutAndDateFinBetween(StatutContrat statut, LocalDate debut, LocalDate fin);

    @Query("SELECT c FROM Contrat c WHERE c.statut = :statut AND c.dateFin BETWEEN :debut AND :fin")
    List<Contrat> findContratsExpirantBientot(StatutContrat statut, LocalDate debut, LocalDate fin);

    @Query(value = "select nextval('seq_contrat_numero')", nativeQuery = true)
    long prochainNumero();
}
