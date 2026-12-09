package mg.itu.rh.socle.repository;

import mg.itu.rh.socle.model.RegleApprobation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface RegleApprobationRepository extends JpaRepository<RegleApprobation, Long> {

    List<RegleApprobation> findByTypeDocumentOrderByNiveau(String typeDocument);

    @Query("SELECT r FROM RegleApprobation r WHERE r.typeDocument = :typeDocument AND (:montant >= r.montantMin OR r.montantMin IS NULL) AND (:montant <= r.montantMax OR r.montantMax IS NULL) ORDER BY r.niveau")
    List<RegleApprobation> findByTypeDocumentAndMontant(@Param("typeDocument") String typeDocument, @Param("montant") BigDecimal montant);
}
