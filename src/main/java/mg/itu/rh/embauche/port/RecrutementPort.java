package mg.itu.rh.embauche.port;

import java.util.List;
import java.util.Optional;

/**
 * Interface vers le module 2 (recrutement).
 * Le module 3 ne connait pas les tables candidat, candidature et offre : le
 * membre 3 fournit l'implementation reelle.
 * Toutes les methodes sont appelees dans la transaction du module 3.
 */
public interface RecrutementPort {

    Optional<CandidatureInfo> trouverCandidature(Long idCandidature);

    /** Candidatures au statut RETENUE (decision finale du module 2). */
    List<CandidatureInfo> listerCandidaturesRetenues();

    /**
     * Liste d'attente (F6) : le module 2 fait passer le candidat suivant de l'offre
     * au statut RETENUE
     * et le renvoie ; vide si la liste d'attente est epuisee.
     */
    Optional<CandidatureInfo> retenirSuivantEnAttente(Long idOffre);

    /** A l'envoi de la proposition : candidature PROPOSITION_ENVOYEE. */
    void marquerPropositionEnvoyee(Long idCandidature);

    /** Proposition acceptee et employe cree : candidature ACCEPTEE. */
    void marquerAcceptee(Long idCandidature);

    /** Proposition refusee par le candidat ou expiree : candidature REFUSEE. */
    void marquerRefusee(Long idCandidature, String motif);

    /**
     * Effectif atteint (M3-RG10) : le module 2 cloture l'offre et notifie les
     * autres candidats en cours.
     */
    void cloturerOffre(Long idOffre, String motif);
}