package mg.itu.rh.embauche.port;

import java.time.LocalDate;

/**
 * Ce dont le module 3 a besoin d'une candidature du module 2.
 * statut : valeur du module 2 ; seule "RETENUE" autorise une proposition
 * (M3-RG01).
 */
public record CandidatureInfo(
        Long idCandidature,
        Long idCandidat,
        Long idOffre,
        Long idDemande,
        String nom,
        String prenom,
        LocalDate dateNaissance,
        String email,
        String telephone,
        String adresse,
        String statut) {

    public static final String RETENUE = "RETENUE";

    public boolean isRetenue() {
        return RETENUE.equals(statut);
    }

    public String nomComplet() {
        return prenom == null || prenom.isBlank() ? nom : prenom + " " + nom;
    }
}