package mg.itu.rh.recrutement.repository;

import jakarta.persistence.LockModeType;
import mg.itu.rh.recrutement.model.Candidature;
import mg.itu.rh.recrutement.model.StatutCandidature;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CandidatureRepository extends JpaRepository<Candidature, Long>, JpaSpecificationExecutor<Candidature> {
    boolean existsByOffreIdAndCandidatId(Long idOffre, Long idCandidat);
    Optional<Candidature> findByOffreIdAndCandidatId(Long idOffre, Long idCandidat);
    List<Candidature> findByStatut(StatutCandidature statut);
    List<Candidature> findByOffreId(Long idOffre);
    long countByOffreIdAndStatutIn(Long idOffre, Collection<StatutCandidature> statuts);
    List<Candidature> findByOffreIdAndStatutOrderByDateCandidatureAsc(Long idOffre, StatutCandidature statut);

    //@Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Candidature> findById(Long id);
}
