package mg.itu.rh.reception.model;

public enum TypeReclamation {
    NON_CONFORMITE("Non-conformité"),
    MAUVAISE_QUALITE("Mauvaise qualité"),
    RETARD("Retard de livraison"),
    MANQUANT("Quantité manquante"),
    SURPLUS("Surplus non commandé"),
    AUTRE("Autre");

    private final String libelle;

    TypeReclamation(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}