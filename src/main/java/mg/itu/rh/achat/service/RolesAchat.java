package mg.itu.rh.achat.service;

import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.socle.UtilisateurCourant;

import java.util.Set;

public final class RolesAchat {
    public static final Set<String> ACHAT   = Set.of("ACHETEUR");
    public static final Set<String> FINANCE = Set.of("FINANCE", "CHEF_COMPTABLE", "DIRECTEUR_FINANCIER");
    public static final Set<String> DG      = Set.of("DIRECTION_GENERALE");

    private RolesAchat() {}

    /** Contrôle côté serveur, pas seulement dans l'écran. */
    public static void exiger(UtilisateurCourant user, Set<String> roles, String message) {
        if (user.getRole() == null || !roles.contains(user.getRole())) {
            throw new RegleMetierException(message);
        }
    }
}
