package mg.itu.rh.conge.repository;

import mg.itu.rh.conge.model.TypeConge;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TypeCongeRepository extends JpaRepository<TypeConge, Long> {
    Optional<TypeConge> findByCode(String code);
}
