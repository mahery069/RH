package mg.itu.rh.besoin.repository;

import mg.itu.rh.besoin.model.DecisionValidation;
import mg.itu.rh.besoin.model.RoleValidation;
import mg.itu.rh.besoin.model.StatutDemande;
import mg.itu.rh.besoin.model.Validation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ValidationRepository extends JpaRepository<Validation, Long> {

    List<Validation> findByDemandeIdOrderByIdAsc(Long idDemande);

    Optional<Validation> findFirstByDemandeIdAndDecisionOrderByIdDesc(Long idDemande, DecisionValidation decision);

    @Query("select v from Validation v join fetch v.demande d "
            + "where v.decision = mg.itu.rh.besoin.model.DecisionValidation.EN_ATTENTE "
            + "and v.roleRequis = :role and d.statut in :statuts order by v.dateCreation asc")
    List<Validation> findEnAttente(@Param("role") RoleValidation role,
                                   @Param("statuts") Collection<StatutDemande> statuts);
}
