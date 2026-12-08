package mg.itu.rh.recrutement.repository;

import jakarta.persistence.LockModeType;
import mg.itu.rh.recrutement.model.OffreRecrutement;
import mg.itu.rh.recrutement.model.StatutOffre;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OffreRecrutementRepository extends JpaRepository<OffreRecrutement, Long> {

    Optional<OffreRecrutement> findByDemandeId(Long idDemande);

    boolean existsByDemandeId(Long idDemande);

    boolean existsByReference(String reference);

    boolean existsByDemandeIdAndStatutIn(Long idDemande, Collection<StatutOffre> statuts);

    List<OffreRecrutement> findByStatutIn(Collection<StatutOffre> statuts);

    List<OffreRecrutement> findByStatut(StatutOffre statut);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from OffreRecrutement o where o.id = :id")
    Optional<OffreRecrutement> findByIdForUpdate(Long id);

    @Query(value = "SELECT nextval('offre_recrutement_sequence')", nativeQuery = true)
    Long nextReferenceNumber();
}
