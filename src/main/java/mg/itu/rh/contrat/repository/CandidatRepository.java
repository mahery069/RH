package mg.itu.rh.contrat.repository;

import mg.itu.rh.contrat.model.Candidat;
import mg.itu.rh.contrat.model.StatutCandidat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository("contratCandidatRepository")
public interface CandidatRepository extends JpaRepository<Candidat, Long> {

    Optional<Candidat> findByReference(String reference);

    List<Candidat> findByStatut(StatutCandidat statut);

    List<Candidat> findByPosteId(Long posteId);
}
