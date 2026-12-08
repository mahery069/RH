package mg.itu.rh.socle;

/** Fourni par le module 0. A appeler dans la meme transaction que le changement d'etat. */
public interface JournalService {
    void enregistrer(String entite, Long idEntite, String action,
                     String ancienEtat, String nouvelEtat, String commentaire);
}
