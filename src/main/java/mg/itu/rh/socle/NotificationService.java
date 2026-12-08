package mg.itu.rh.socle;

/** Fourni par le module 0. */
public interface NotificationService {
    void notifier(Long idDestinataire, String message, String lien);
    void notifierRole(String role, String message, String lien);
}
