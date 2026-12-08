package mg.itu.rh.dossier.repository;

import mg.itu.rh.dossier.model.HistoriqueStatutEmploye;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Optional;

public interface HistoriqueStatutEmployeRepository extends JpaRepository<HistoriqueStatutEmploye, Long> {
    Optional<HistoriqueStatutEmploye> findFirstByEmployeIdAndDateFinIsNullOrderByDateDebutDesc(Long employeId);

    @Query("""
        select h from HistoriqueStatutEmploye h
        where h.employe.id = :employeId
          and h.dateDebut <= :date
          and (h.dateFin is null or h.dateFin >= :date)
        order by h.dateDebut desc, h.id desc
        """)
    Optional<HistoriqueStatutEmploye> trouverAlaDate(
            @Param("employeId") Long employeId, @Param("date") LocalDate date);
}
