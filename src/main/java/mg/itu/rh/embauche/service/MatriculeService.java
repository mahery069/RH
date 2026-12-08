package mg.itu.rh.embauche.service;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Year;

/**
 * T5 / M3-RG07 - Matricule EMP-AAAA-NNNN, numerotation par annee.
 *
 * L'UPSERT est atomique : PostgreSQL verrouille la ligne de l'annee jusqu'a la fin de la transaction,
 * donc deux conversions simultanees obtiennent deux numeros differents.
 * Si la conversion echoue, le compteur est annule avec elle : le numero n'a ete attribue a personne.
 * Un matricule attribue n'est jamais modifie (colonne updatable = false) ni reutilise (contrainte UNIQUE).
 */
@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class MatriculeService {

    private static final String UPSERT = """
            INSERT INTO compteur_matricule(annee, dernier_numero) VALUES (:annee, 1)
            ON CONFLICT (annee) DO UPDATE SET dernier_numero = compteur_matricule.dernier_numero + 1
            RETURNING dernier_numero""";

    private final EntityManager em;

    public String generer() {
        int annee = Year.now().getValue();
        Number numero = (Number) em.createNativeQuery(UPSERT).setParameter("annee", annee).getSingleResult();
        return String.format("EMP-%d-%04d", annee, numero.intValue());
    }
}
