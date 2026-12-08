package mg.itu.rh.temps.port;

import mg.itu.rh.temps.model.RegimeJour;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface RegimeTravailPort {

    /**
     * Retourne le régime actif d'un employé à une date donnée
     */
    Optional<RegimeInfo> regimeActif(Long idEmploye, LocalDate date);

    /**
     * Retourne les horaires d'un jour pour un régime donné
     */
    Optional<RegimeJour> horairesDuJour(Long idRegime, Integer jourSemaine);

    /**
     * Vérifie si une date est un jour travaillé pour un employé
     */
    boolean estJourTravaille(Long idEmploye, LocalDate date);

    /**
     * Retourne les heures théoriques pour une date
     */
    Double heuresTheoriques(Long idEmploye, LocalDate date);

    Optional<LocalTime> heureFinTheorique(Long idEmploye, LocalDate date);

    /**
     * DTO pour les informations de régime
     */
    record RegimeInfo(Long id, String code, String libelle, Double heuresParJour, Double heuresParSemaine, Integer toleranceRetardMinutes) {
    }
}
