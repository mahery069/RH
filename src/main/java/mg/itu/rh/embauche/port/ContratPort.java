package mg.itu.rh.embauche.port;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import mg.itu.rh.embauche.model.TypeContrat;

/**
 * Interface vers le module 4 (contrat, affectation, onboarding).
 * Le membre 5 fournit l'implementation reelle. Les methodes de creation sont
 * appelees dans la transaction
 * de conversion du module 3 (M3-RG08) : si l'une leve une exception, rien n'est
 * cree.
 * Elles doivent donc rejoindre la transaction (Propagation.REQUIRED, le
 * defaut), jamais REQUIRES_NEW.
 */
public interface ContratPort {

    /**
     * Contrat initial au statut prevu par le module 4 (cree). Retourne l'id du
     * contrat.
     */
    Long creerContratInitial(Long idEmploye, Long idPoste, TypeContrat type, LocalDate dateDebut,
            BigDecimal salaire, Long idProposition);

    /**
     * Affectation de l'employe au poste a partir de la date de debut. Retourne l'id
     * de l'affectation.
     */
    Long creerAffectation(Long idEmploye, Long idPoste, LocalDate dateDebut, Long idContrat);

    List<ContratResume> contratsDe(Long idEmploye);

    List<AffectationResume> affectationsDe(Long idEmploye);

    /** Avancement lisible, par exemple "2 / 6 taches". */
    Optional<String> avancementOnboarding(Long idEmploye);
}