package mg.itu.rh.socle.service;

import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.UtilisateurCourant;
import mg.itu.rh.socle.dto.UtilisateurForm;
import mg.itu.rh.socle.model.Role;
import mg.itu.rh.socle.model.Utilisateur;
import mg.itu.rh.socle.repository.RoleRepository;
import mg.itu.rh.socle.repository.UtilisateurRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class UtilisateurService {

    private static final int LONGUEUR_MIN_MOT_DE_PASSE = 8;

    private final UtilisateurRepository repo;
    private final RoleRepository roleRepo;
    private final PasswordEncoder encoder;
    private final JournalService journal;
    private final AccessGuard guard;
    private final UtilisateurCourant courant;

    public Utilisateur creer(UtilisateurForm f) {
        guard.requireRole("ADMIN");
        String login = f.getLogin().trim();
        if (repo.existsByLogin(login)) {
            throw new RegleMetierException("Le login " + login + " existe deja");
        }
        validerMotDePasse(f.getMotDePasse(), true);

        Utilisateur u = new Utilisateur();
        u.setLogin(login);
        u.setMotDePasseHash(encoder.encode(f.getMotDePasse()));
        appliquer(u, f);
        u = repo.save(u);
        journal.enregistrer("UTILISATEUR", u.getId(), "CREER", null, "ACTIF", login + " (" + u.getRole().getCode() + ")");
        return u;
    }

    /** Le login ne change pas. Un mot de passe vide laisse le mot de passe actuel. */
    public Utilisateur modifier(Long id, UtilisateurForm f) {
        guard.requireRole("ADMIN");
        Utilisateur u = getById(id);
        if (f.getMotDePasse() != null && !f.getMotDePasse().isBlank()) {
            validerMotDePasse(f.getMotDePasse(), false);
            u.setMotDePasseHash(encoder.encode(f.getMotDePasse()));
        }
        if (!f.isActif() && id.equals(courant.getId())) {
            throw new RegleMetierException("Vous ne pouvez pas desactiver votre propre compte");
        }
        appliquer(u, f);
        u = repo.save(u);
        journal.enregistrer("UTILISATEUR", id, "MODIFIER", null, null, u.getLogin());
        return u;
    }

    public Utilisateur changerActif(Long id, boolean actif) {
        guard.requireRole("ADMIN");
        Utilisateur u = getById(id);
        if (!actif && id.equals(courant.getId())) {
            throw new RegleMetierException("Vous ne pouvez pas desactiver votre propre compte");
        }
        boolean ancien = u.isActif();
        u.setActif(actif);
        repo.save(u);
        journal.enregistrer("UTILISATEUR", id, actif ? "ACTIVER" : "DESACTIVER",
                ancien ? "ACTIF" : "INACTIF", actif ? "ACTIF" : "INACTIF", u.getLogin());
        return u;
    }

    @Transactional(readOnly = true)
    public Utilisateur getById(Long id) {
        return repo.findById(id).orElseThrow(() -> new RegleMetierException("Utilisateur introuvable : " + id));
    }

    @Transactional(readOnly = true)
    public List<Role> listerRoles() {
        return roleRepo.findAll();
    }

    @Transactional(readOnly = true)
    public Page<Utilisateur> search(String login, Long roleId, Boolean actif, Pageable pageable) {
        Specification<Utilisateur> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (login != null && !login.isBlank()) {
                p.add(cb.like(cb.lower(root.get("login")), "%" + login.trim().toLowerCase() + "%"));
            }
            if (roleId != null) {
                p.add(cb.equal(root.get("role").get("id"), roleId));
            }
            if (actif != null) {
                p.add(cb.equal(root.get("actif"), actif));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
        return repo.findAll(spec, pageable);
    }

    private void appliquer(Utilisateur u, UtilisateurForm f) {
        u.setRole(roleRepo.findById(f.getRoleId())
                .orElseThrow(() -> new RegleMetierException("Role introuvable : " + f.getRoleId())));
        u.setActif(f.isActif());
        u.setIdEmploye(f.getIdEmploye());
        u.setIdCandidat(f.getIdCandidat());
    }

    private void validerMotDePasse(String motDePasse, boolean obligatoire) {
        boolean vide = motDePasse == null || motDePasse.isBlank();
        if (vide && obligatoire) {
            throw new RegleMetierException("Le mot de passe est obligatoire");
        }
        if (!vide && motDePasse.length() < LONGUEUR_MIN_MOT_DE_PASSE) {
            throw new RegleMetierException("Le mot de passe doit contenir au moins " + LONGUEUR_MIN_MOT_DE_PASSE + " caracteres");
        }
    }
}