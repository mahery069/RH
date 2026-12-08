package mg.itu.rh.embauche.repository;

import mg.itu.rh.embauche.model.PropositionEmbauche;
import mg.itu.rh.embauche.model.StatutPropositionEnum;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface PropositionEmbaucheRepository
        extends JpaRepository<PropositionEmbauche, Long>, JpaSpecificationExecutor<PropositionEmbauche> {

    boolean existsByIdCandidatureAndStatutIn(Long idCandidature, Collection<StatutPropositionEnum> statuts);

    List<PropositionEmbauche> findByIdCandidatureOrderByIdDesc(Long idCandidature);

    List<PropositionEmbauche> findByEmployeIdOrderByIdDesc(Long idEmploye);

    long countByDemandeIdAndStatut(Long idDemande, StatutPropositionEnum statut);

    long countByStatut(StatutPropositionEnum statut);

    /**
     * Envoyees dont la date limite est depassee (M3-RG04).
     */
    List<PropositionEmbauche> findByStatutAndDateLimiteReponseBefore(StatutPropositionEnum statut, LocalDate date);

    /**
     * Propositions passees par l'etat ENVOYEE (y compris celles qui ont recu une
     * reponse ou expire).
     */
    @Query("select count(p) from PropositionEmbauche p where p.dateEnvoi is not null")
    long compterEnvoyees();

    @Query("select p from PropositionEmbauche p where p.dateEnvoi is not null and p.dateReponse is not null "
            + "and p.statut in :statuts")
    List<PropositionEmbauche> findRepondues(Collection<StatutPropositionEnum> statuts);

    @Query("select p.dateReponse from PropositionEmbauche p where p.statut = :statut and p.dateReponse >= :depuis")
    List<LocalDateTime> datesReponse(StatutPropositionEnum statut, LocalDateTime depuis);

    @Query(value = "select nextval('seq_proposition_reference')", nativeQuery = true)
    long prochainNumeroReference();
}