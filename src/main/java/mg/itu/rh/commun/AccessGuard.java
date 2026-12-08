package mg.itu.rh.commun;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.socle.UtilisateurCourant;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/** Controle simple du role de l'utilisateur connecte. */
@Component
@RequiredArgsConstructor
public class AccessGuard {

    private final UtilisateurCourant utilisateur;

    public void requireRole(String... rolesAutorises) {
        String role = utilisateur.getRole();
        boolean autorise = Arrays.asList(rolesAutorises).contains(role);
        if (!autorise) {
            throw new RegleMetierException("Action non autorisee pour le role " + role);
        }
    }

    public boolean hasRole(String role) {
        return role.equals(utilisateur.getRole());
    }
}
