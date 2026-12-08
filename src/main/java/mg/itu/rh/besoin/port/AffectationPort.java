package mg.itu.rh.besoin.port;

/**
 * Interface vers le module 4 (contrat et affectation).
 * Le module 1 ne connait pas la table affectation : le membre 5 fournit l'implementation reelle.
 */
public interface AffectationPort {

    /** Nombre d'affectations actives sur un poste (places occupees). */
    long compterAffectationsActives(Long idPoste);

    /** Vrai si l'affectation existe, est active et porte sur ce poste (pour un remplacement). */
    boolean affectationActiveSurPoste(Long idAffectation, Long idPoste);
}
