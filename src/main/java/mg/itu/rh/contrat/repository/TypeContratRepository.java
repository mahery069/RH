package mg.itu.rh.contrat.repository;

import mg.itu.rh.contrat.model.TypeContrat;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TypeContratRepository extends JpaRepository<TypeContrat, Long> {
    boolean existsByCode(String code);

    Optional<TypeContrat> findByCode(String code);
}
