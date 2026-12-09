package mg.itu.rh.reception.model;

public enum StatutBonReception {
    BROUILLON,      // En cours de saisie
    VALIDE,         // Validé -> appelle M5 pour entrée stock
    ANNULE
}