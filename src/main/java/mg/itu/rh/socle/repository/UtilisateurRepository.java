package mg.itu.rh.socle.repository;

import mg.itu.rh.socle.model.Utilisateur;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long>, JpaSpecificationExecutor<Utilisateur> {

    Optional<Utilisateur> findByLogin(String login);

    boolean existsByLogin(String login);

    List<Utilisateur> findByRoleCodeAndActifTrue(String codeRole);

    Optional<Utilisateur> findByIdEmploye(Long employeId);
}