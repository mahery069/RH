package mg.itu.rh.embauche.port;

import java.time.LocalDate;

/** Vue minimale d'un contrat du module 4 pour la fiche employe (E06). */
public record ContratResume(Long id, String type, LocalDate dateDebut, LocalDate dateFin, String statut) {
}