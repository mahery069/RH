package mg.itu.rh.reception.repository;

import mg.itu.rh.reception.model.BonRetour;
import mg.itu.rh.reception.model.StatutBonRetour;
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
public interface ReceptionBonRetourRepository extends JpaRepository<BonRetour, Long> {

    List<BonRetour> findByIdBr(Long idBr);

    List<BonRetour> findByIdFournisseur(Long idFournisseur);

    List<BonRetour> findByStatut(StatutBonRetour statut);

    Optional<BonRetour> findByNumero(String numero);

    @Query("SELECT br FROM ReceptionBonRetour br WHERE (:idBr IS NULL OR br.idBr = :idBr) " +
           "AND (:idFournisseur IS NULL OR br.idFournisseur = :idFournisseur) " +
           "AND (:statut IS NULL OR br.statut = :statut) " +
           "AND (:dateDebut IS NULL OR br.dateRetour >= :dateDebut) " +
           "AND (:dateFin IS NULL OR br.dateRetour <= :dateFin) " +
           "ORDER BY br.dateRetour DESC, br.id DESC")
    Page<BonRetour> findWithFiltres(
            @Param("idBr") Long idBr,
            @Param("idFournisseur") Long idFournisseur,
            @Param("statut") StatutBonRetour statut,
            @Param("dateDebut") LocalDate dateDebut,
            @Param("dateFin") LocalDate dateFin,
            Pageable pageable);
}