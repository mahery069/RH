package mg.itu.rh.socle.repository;

import mg.itu.rh.socle.model.SequenceNumerotation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SequenceNumerotationRepository extends JpaRepository<SequenceNumerotation, Long> {
    Optional<SequenceNumerotation> findByCodeTypeAndPrefixeAnnee(String codeType, Integer prefixeAnnee);

    @Query("SELECT s FROM SequenceNumerotation s WHERE s.codeType = :codeType AND s.prefixeAnnee = :prefixeAnnee")
    Optional<SequenceNumerotation> findByCodeTypeAndPrefixeAnneeForUpdate(@Param("codeType") String codeType, @Param("prefixeAnnee") Integer prefixeAnnee);

    boolean existsByCodeTypeAndPrefixeAnnee(String codeType, Integer prefixeAnnee);
}
