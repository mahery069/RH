package mg.itu.rh.reception.repository;

import mg.itu.rh.reception.model.BonLivraison;
import mg.itu.rh.reception.model.StatutBonLivraison;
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
public interface BonLivraisonRepository extends JpaRepository<BonLivraison, Long> {

    List<BonLivraison> findByIdBc(Long idBc);

    List<BonLivraison> findByIdFournisseur(Long idFournisseur);

    List<BonLivraison> findByStatut(StatutBonLivraison statut);

    List<BonLivraison> findByIdBcAndStatut(Long idBc, StatutBonLivraison statut);

    @Query("SELECT bl FROM BonLivraison bl WHERE (:idBc IS NULL OR bl.idBc = :idBc) " +
           "AND (:idFournisseur IS NULL OR bl.idFournisseur = :idFournisseur) " +
           "AND (:statut IS NULL OR bl.statut = :statut) " +
           "AND (:dateDebut IS NULL OR bl.dateLivraison >= :dateDebut) " +
           "AND (:dateFin IS NULL OR bl.dateLivraison <= :dateFin) " +
           "ORDER BY bl.dateLivraison DESC, bl.id DESC")
    Page<BonLivraison> findWithFiltres(
            @Param("idBc") Long idBc,
            @Param("idFournisseur") Long idFournisseur,
            @Param("statut") StatutBonLivraison statut,
            @Param("dateDebut") LocalDate dateDebut,
            @Param("dateFin") LocalDate dateFin,
            Pageable pageable);

    Optional<BonLivraison> findByNumeroBlFournisseurAndIdFournisseur(String numeroBlFournisseur, Long idFournisseur);
}