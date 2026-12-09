package mg.itu.rh.socle;

/**
 * Envoi d'e-mails reels (SMTP). Fourni par le module 0.
 * L'envoi part APRES le commit de la transaction en cours : si la transaction echoue,
 * aucun e-mail n'est envoye ; si le serveur SMTP echoue, la transaction metier n'est pas annulee.
 */
public interface EmailService {
    void envoyer(String destinataire, String sujet, String contenu);

    /** Variante HTML (boutons, mise en forme). Par defaut : envoi texte brut. */
    default void envoyerHtml(String destinataire, String sujet, String html) {
        envoyer(destinataire, sujet, html);
    }
}