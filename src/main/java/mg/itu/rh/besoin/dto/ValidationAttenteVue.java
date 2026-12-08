package mg.itu.rh.besoin.dto;

import mg.itu.rh.besoin.model.Validation;

public class ValidationAttenteVue {
    private final Validation validation;
    private final long joursAttente;
    private final boolean enRetard;

    public ValidationAttenteVue(Validation validation, long joursAttente, boolean enRetard) {
        this.validation = validation;
        this.joursAttente = joursAttente;
        this.enRetard = enRetard;
    }

    public Validation getValidation() { return validation; }
    public long getJoursAttente() { return joursAttente; }
    public boolean isEnRetard() { return enRetard; }
}
