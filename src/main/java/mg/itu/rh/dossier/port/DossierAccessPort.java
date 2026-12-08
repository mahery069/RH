package mg.itu.rh.dossier.port;

import mg.itu.rh.dossier.model.HabilitationDossier.Rubrique;

import java.util.List;

public interface DossierAccessPort {

    /**
     * Vérifie si l'utilisateur actuel peut voir la rubrique spécifiée pour l'employé donné
     */
    boolean peutVoir(Long idEmploye, Rubrique rubrique);

    /**
     * Vérifie si l'utilisateur actuel peut modifier la rubrique spécifiée pour l'employé donné
     */
    boolean peutModifier(Long idEmploye, Rubrique rubrique);

    /**
     * Retourne la liste des IDs des employés que l'utilisateur actuel peut voir
     */
    List<Long> idEmployesVisibles();

    /**
     * Retourne le niveau d'accès (AUCUN, LECTURE, ECRITURE) pour la rubrique spécifiée
     */
    String niveauAcces(Long idEmploye, Rubrique rubrique);
}
