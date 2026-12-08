package mg.itu.rh.socle;

import java.math.BigDecimal;
import java.util.Optional;

/** Fourni par le module 0. Lit les valeurs de la table parametre_systeme. */
public interface ParametreService {
    Optional<BigDecimal> getDecimal(String code);
    int getInt(String code, int valeurParDefaut);

    default int getIntObligatoire(String code) {
        int valeur = getInt(code, -1);
        if (valeur < 0) {
            throw new IllegalStateException("Paramètre obligatoire manquant : " + code);
        }
        return valeur;
    }

    default int getIntObligatoireAvecFallback(int valeurParDefaut, String... codes) {
        for (String code : codes) {
            int valeur = getInt(code, -1);
            if (valeur >= 0) {
                return valeur;
            }
        }
        return valeurParDefaut;
    }
}
