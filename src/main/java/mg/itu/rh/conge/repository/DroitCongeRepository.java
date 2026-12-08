package mg.itu.rh.conge.repository;

import mg.itu.rh.conge.model.DroitConge;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DroitCongeRepository extends JpaRepository<DroitConge, Long> {
    List<DroitConge> findByTypeContratId(Long typeContratId);
}
