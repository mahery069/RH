package mg.itu.rh.dossier.repository;

import mg.itu.rh.dossier.model.ContactUrgence;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ContactUrgenceRepository extends JpaRepository<ContactUrgence, Long> {
    List<ContactUrgence> findByEmployeIdOrderByOrdre(Long employeId);
}
