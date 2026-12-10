package mg.itu.rh.socle;

/**
 * Envoi d'e-mails reels (SMTP). Fourni par le module 0.
 * L'envoi part APRES le commit de la transaction en cours : si la transaction echoue,
 * aucun e-mail n'est envoye ; si le serveur SMTP echoue, la transaction metier n'est pas annulee.
 */
public interface EmailService {

    record PieceJointe(String nomFichier, byte[] contenu, String typeMime) {}

    void envoyer(String destinataire, String sujet, String contenu);

    /** Variante HTML (boutons, mise en forme). Par defaut : envoi texte brut. */
    default void envoyerHtml(String destinataire, String sujet, String html) {
        envoyer(destinataire, sujet, html);
    }

    /** HTML + pieces jointes. Par defaut : delegue a envoyerHtml (pieces jointes ignorees). */
    default void envoyerHtmlAvecPiecesJointes(String destinataire, String sujet, String html,
                                              java.util.List<PieceJointe> pieces) {
        envoyerHtml(destinataire, sujet, html);
    }
}