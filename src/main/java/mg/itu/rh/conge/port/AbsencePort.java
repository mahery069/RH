package mg.itu.rh.conge.port;

import mg.itu.rh.conge.model.Absence;

import java.time.LocalDate;
import java.util.List;

public interface AbsencePort {

    /**
     * Vérifie si un employé est absent sur une période donnée
     */
    boolean estAbsent(Long idEmploye, LocalDate date);

    /**
     * Vérifie si un employé est absent sur une période donnée (avec chevauchement)
     */
    boolean estAbsentSurPeriode(Long idEmploye, LocalDate debut, LocalDate fin);

    /**
     * Retourne les absences d'un employé sur une période
     */
    List<Absence> absencesSurPeriode(Long idEmploye, LocalDate debut, LocalDate fin);

    /**
     * Retourne le nombre de jours d'absence sur une période
     */
    Double joursAbsence(Long idEmploye, LocalDate debut, LocalDate fin);
}
