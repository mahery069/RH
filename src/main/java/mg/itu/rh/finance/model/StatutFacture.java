package mg.itu.rh.finance.model;

/**
 * Statuts facture fournisseur (M4).
 * Note : validation et règlement sont distincts dans le cours ;
 * ici on combine pour rester compatible avec le squelette existant,
 * tout en supportant BLOQUEE / PARTIELLEMENT_PAYEE.
 */
public enum StatutFacture {
    BROUILLON,
    REÇUE,
    RAPPROCHEE,
    BLOQUEE,
    VALIDEE,
    PARTIELLEMENT_PAYEE,
    PAYEE,
    ANNULEE
}
