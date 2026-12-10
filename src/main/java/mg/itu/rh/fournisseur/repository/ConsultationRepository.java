package mg.itu.rh.fournisseur.repository;

import mg.itu.rh.fournisseur.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Collection;

public interface ConsultationRepository
        extends JpaRepository<Consultation, Long>, JpaSpecificationExecutor<Consultation> {
    boolean existsByIdDaAndStatutIn(Long idDa, Collection<StatutConsultation> statuts);
}
