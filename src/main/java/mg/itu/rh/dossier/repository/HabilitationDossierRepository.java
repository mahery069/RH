package mg.itu.rh.dossier.repository;

import mg.itu.rh.dossier.model.HabilitationDossier;
import mg.itu.rh.dossier.model.HabilitationDossier.NiveauAcces;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface HabilitationDossierRepository extends JpaRepository<HabilitationDossier, Long> {
    Optional<HabilitationDossier> findByRoleAndRubrique(String role, String rubrique);
}
