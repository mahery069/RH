package mg.itu.rh.commun;

/** Violation d'une regle de gestion : le message est affiche tel quel a l'utilisateur. */
public class RegleMetierException extends RuntimeException {
    public RegleMetierException(String message) {
        super(message);
    }
}
