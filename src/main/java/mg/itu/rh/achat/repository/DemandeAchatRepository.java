package mg.itu.rh.achat.repository;

import mg.itu.rh.achat.model.DemandeAchat;
import mg.itu.rh.achat.model.StatutDemandeAchat;
import mg.itu.rh.contrat.model.Employe;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DemandeAchatRepository extends JpaRepository<DemandeAchat, Long>, JpaSpecificationExecutor<DemandeAchat> {

    Optional<DemandeAchat> findByReference(String reference);

    List<DemandeAchat> findByStatut(StatutDemandeAchat statut);

    List<DemandeAchat> findByStatutIn(List<StatutDemandeAchat> statuts);

    List<DemandeAchat> findByDateSoumissionBetween(LocalDate debut, LocalDate fin);

    List<DemandeAchat> findByDemandeur(Employe demandeur);

    Optional<DemandeAchat> findByReference(String reference);

    @Query("SELECT COUNT(d) FROM DemandeAchat d WHERE d.statut = :statut")
    long countByStatut(StatutDemandeAchat statut);

    @Query(value = "select nextval('seq_demande_achat_reference')", nativeQuery = true)
    long prochainNumeroReference();
}
