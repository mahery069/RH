package mg.itu.rh.contrat.repository;

import mg.itu.rh.contrat.model.TypeDocumentAdmin;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TypeDocumentAdminRepository extends JpaRepository<TypeDocumentAdmin, Long> {
    boolean existsByCodeIgnoreCase(String code);
}
