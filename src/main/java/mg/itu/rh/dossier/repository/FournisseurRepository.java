package mg.itu.rh.dossier.repository;

import mg.itu.rh.dossier.model.Fournisseur;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface FournisseurRepository extends JpaRepository<Fournisseur, Long>,
        JpaSpecificationExecutor<Fournisseur> {
    boolean existsByCode(String code);
    Fournisseur findByCode(String code);
    boolean existsByNif(String nif);
    boolean existsByNifAndIdNot(String nif, Long id);
    Optional<Fournisseur> findByRaisonSociale(String raisonSociale);
}
