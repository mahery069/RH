package mg.itu.rh.reception.repository;

import mg.itu.rh.reception.model.Reclamation;
import mg.itu.rh.reception.model.StatutReclamation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface ReclamationRepository extends JpaRepository<Reclamation, Long> {

    List<Reclamation> findByIdBc(Long idBc);

    List<Reclamation> findByIdBcLigne(Long idBcLigne);

    List<Reclamation> findByStatut(StatutReclamation statut);

    Optional<Reclamation> findByNumero(String numero);

    @Query("SELECT r FROM Reclamation r WHERE (:idBc IS NULL OR r.idBc = :idBc) " +
           "AND (:idBcLigne IS NULL OR r.idBcLigne = :idBcLigne) " +
           "AND (:statut IS NULL OR r.statut = :statut) " +
           "AND (:dateDebut IS NULL OR r.dateReclamation >= :dateDebut) " +
           "AND (:dateFin IS NULL OR r.dateReclamation <= :dateFin) " +
           "ORDER BY r.dateReclamation DESC, r.id DESC")
    Page<Reclamation> findWithFiltres(
            @Param("idBc") Long idBc,
            @Param("idBcLigne") Long idBcLigne,
            @Param("statut") StatutReclamation statut,
            @Param("dateDebut") LocalDate dateDebut,
            @Param("dateFin") LocalDate dateFin,
            Pageable pageable);

    /** Vérifie si une réclamation existe déjà pour cette ligne de BC avec cette quantité */
    boolean existsByIdBcLigneAndQuantiteConcernee(Long idBcLigne, java.math.BigDecimal quantite);
}