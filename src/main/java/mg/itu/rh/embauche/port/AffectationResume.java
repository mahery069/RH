package mg.itu.rh.embauche.port;

import java.time.LocalDate;

/** Vue minimale d'une affectation du module 4 pour la fiche employe (E06). */
public record AffectationResume(Long id, Long idPoste, String poste, LocalDate dateDebut, LocalDate dateFin) {
}