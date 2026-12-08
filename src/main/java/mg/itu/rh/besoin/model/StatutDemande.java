package mg.itu.rh.besoin.model;

public enum StatutDemande {
    BROUILLON, SOUMISE, VALIDEE_RH, VALIDEE_FINANCE, VALIDEE_DIRECTION, LANCEE, REJETEE, ANNULEE;

    /** La demande attend une decision d'un validateur (RH, Finance ou Direction). */
    public boolean isEnValidation() {
        return this == SOUMISE || this == VALIDEE_RH || this == VALIDEE_FINANCE;
    }

    /** La demande n'est ni terminee ni annulee ni rejetee. */
    public boolean isOuverte() {
        return this == BROUILLON || isEnValidation() || this == VALIDEE_DIRECTION;
    }
}
