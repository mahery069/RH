package mg.itu.rh.socle.security;

import mg.itu.rh.socle.UtilisateurCourant;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** Implementation reelle de l'interface utilisee par tous les modules. Remplace StubUtilisateurCourant. */
@Component
public class UtilisateurCourantImpl implements UtilisateurCourant {

    @Override
    public Long getId() {
        UtilisateurDetails d = courant();
        return d == null ? null : d.getId();
    }

    @Override
    public String getRole() {
        UtilisateurDetails d = courant();
        return d == null ? null : d.getRole();
    }

    private UtilisateurDetails courant() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UtilisateurDetails details) {
            return details;
        }
        return null;
    }
}