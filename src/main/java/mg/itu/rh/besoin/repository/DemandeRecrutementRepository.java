package mg.itu.rh.besoin.repository;

import mg.itu.rh.besoin.model.DemandeRecrutement;
import mg.itu.rh.besoin.model.StatutDemande;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;

public interface DemandeRecrutementRepository
        extends JpaRepository<DemandeRecrutement, Long>, JpaSpecificationExecutor<DemandeRecrutement> {

    boolean existsByPosteIdAndStatutIn(Long idPoste, Collection<StatutDemande> statuts);

    @Query(value = "select nextval('seq_demande_reference')", nativeQuery = true)
    long prochainNumeroReference();
}
