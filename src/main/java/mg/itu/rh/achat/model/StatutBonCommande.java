package mg.itu.rh.achat.model;

public enum StatutBonCommande {
    BROUILLON, SOUMIS, APPROUVE, ENVOYE, PARTIELLEMENT_RECU, RECU, CLOTURE, ANNULE,

    // Anciens statuts, gardés pour ne pas casser le code existant. À supprimer quand plus utilisés.
    @Deprecated ACCEPTE, @Deprecated REJETE,
    @Deprecated PARTIELLEMENT_LIVRE, @Deprecated TOTALEMENT_LIVRE
}
