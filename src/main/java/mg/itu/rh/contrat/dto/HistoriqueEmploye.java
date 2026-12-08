package mg.itu.rh.contrat.dto;

import java.time.LocalDate;
import java.util.List;

public record HistoriqueEmploye(
    Long employeId,
    String matricule,
    String nom,
    String prenom,
    List<EvenementHistorique> evenements
) {
    public record EvenementHistorique(
        String type, // "CONTRAT" ou "AFFECTATION"
        String description,
        LocalDate dateDebut,
        LocalDate dateFin,
        String details
    ) {}
}
