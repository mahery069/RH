package mg.itu.rh.achat.repository;

import mg.itu.rh.achat.model.DemandeAchatV2;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DemandeAchatV2Repository extends JpaRepository<DemandeAchatV2, Long>, JpaSpecificationExecutor<DemandeAchatV2> {

    Optional<DemandeAchatV2> findByReference(String reference);

    List<DemandeAchatV2> findByIdDemandeur(Long idDemandeur);

    @Query("SELECT d FROM DemandeAchatV2 d WHERE d.idCentreCout = :idCentreCout")
    List<DemandeAchatV2> findByCentreCoutId(@Param("idCentreCout") Long idCentreCout);

    List<DemandeAchatV2> findByStatut(DemandeAchatV2.Statut statut);

    @Query("SELECT d FROM DemandeAchatV2 d WHERE d.statut = mg.itu.rh.achat.model.DemandeAchatV2.Statut.SOUMISE ORDER BY d.createdAt DESC")
    List<DemandeAchatV2> findSoumisesEnAttente();
}
