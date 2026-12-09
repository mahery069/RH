package mg.itu.rh.socle.repository;

import mg.itu.rh.socle.model.CompteurNumerotation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CompteurNumerotationRepository extends JpaRepository<CompteurNumerotation, Long> {

    Optional<CompteurNumerotation> findByPrefixeAndAnnee(String prefixe, Integer annee);

    @Query("SELECT COALESCE(MAX(c.dernierNumero), 0) FROM CompteurNumerotation c WHERE c.prefixe = :prefixe AND c.annee = :annee")
    Integer findDernierNumero(@Param("prefixe") String prefixe, @Param("annee") Integer annee);
}
