package mg.itu.rh.embauche.dto;

import mg.itu.rh.embauche.model.Employe;

/** Ligne de la liste des employes (E05) : le poste actuel vient des affectations du module 4. */
public record EmployeLigne(Employe employe, String posteActuel) {
}