package mg.itu.rh.besoin.dto;

/** Actions autorisees pour l'utilisateur courant sur une demande donnee. */
public class DemandeActions {
    private final boolean modifier;
    private final boolean soumettre;
    private final boolean annuler;
    private final boolean valider;
    private final boolean lancer;

    public DemandeActions(boolean modifier, boolean soumettre, boolean annuler, boolean valider, boolean lancer) {
        this.modifier = modifier;
        this.soumettre = soumettre;
        this.annuler = annuler;
        this.valider = valider;
        this.lancer = lancer;
    }

    public boolean isModifier() { return modifier; }
    public boolean isSoumettre() { return soumettre; }
    public boolean isAnnuler() { return annuler; }
    public boolean isValider() { return valider; }
    public boolean isLancer() { return lancer; }

    public boolean isAucune() {
        return !(modifier || soumettre || annuler || valider || lancer);
    }
}
