package mg.itu.rh.finance.repository;

import mg.itu.rh.finance.model.EncaissementAffectation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EncaissementAffectationRepository extends JpaRepository<EncaissementAffectation, Long> {

    List<EncaissementAffectation> findByIdEncaissement(Long idEncaissement);

    List<EncaissementAffectation> findByIdFactureClient(Long idFactureClient);
}
