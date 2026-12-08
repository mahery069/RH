package mg.itu.rh.embauche.model;

/** Cycle : BROUILLON -> ENVOYEE -> ACCEPTEE | REFUSEE | EXPIREE. */
public enum StatutPropositionEnum {
    BROUILLON, ENVOYEE, ACCEPTEE, REFUSEE, EXPIREE;

    /** Proposition terminee sans embauche : la RH peut passer au candidat suivant (F6). */
    public boolean isEchec() {
        return this == REFUSEE || this == EXPIREE;
    }
}