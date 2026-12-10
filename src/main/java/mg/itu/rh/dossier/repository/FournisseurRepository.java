package mg.itu.rh.dossier.repository;

import mg.itu.rh.dossier.model.Fournisseur;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface FournisseurRepository extends JpaRepository<Fournisseur, Long> {
    boolean existsByCode(String code);
    Fournisseur findByCode(String code);
}
