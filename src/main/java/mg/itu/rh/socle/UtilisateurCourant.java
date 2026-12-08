package mg.itu.rh.socle;

/** Fourni par le module 0 (securite). Roles : ADMIN, MANAGER, RH, FINANCE, DIRECTION, EVALUATEUR... */
public interface UtilisateurCourant {
    Long getId();
    String getRole();
}
