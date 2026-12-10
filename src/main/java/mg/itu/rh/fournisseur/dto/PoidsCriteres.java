package mg.itu.rh.fournisseur.dto;

public record PoidsCriteres(double prix, double livraison, double paiement, double qualite) {
    public PoidsCriteres normalise() {
        double s = prix + livraison + paiement + qualite;
        if (s <= 0) return new PoidsCriteres(0.25, 0.25, 0.25, 0.25);
        return new PoidsCriteres(prix / s, livraison / s, paiement / s, qualite / s);
    }
}
