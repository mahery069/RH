package mg.itu.rh.finance.repository;

import mg.itu.rh.finance.model.AvoirFournisseur;
import mg.itu.rh.finance.model.AvoirFournisseur.StatutAvoir;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AvoirFournisseurRepository extends JpaRepository<AvoirFournisseur, Long> {

    Optional<AvoirFournisseur> findByNumero(String numero);

    List<AvoirFournisseur> findByIdFournisseur(Long idFournisseur);

    List<AvoirFournisseur> findByStatut(StatutAvoir statut);

    @Query("SELECT SUM(a.montantTtc) FROM AvoirFournisseur a WHERE a.idFournisseur = :idFournisseur AND a.statut = 'IMPUTE'")
    Optional<java.math.BigDecimal> sumMontantsImputesParFournisseur(Long idFournisseur);

    @Query("SELECT a FROM AvoirFournisseur a WHERE a.statut = 'SAISIE' AND a.idFactureImputee IS NULL")
    List<AvoirFournisseur> findAvoirsNonImputes();
}
