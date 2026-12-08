package mg.itu.rh.besoin.dto;

import mg.itu.rh.besoin.model.Departement;

/** Une ligne de l'arbre des departements (niveau 0 = racine). */
public class DepartementLigne {
    private final Departement departement;
    private final int niveau;

    public DepartementLigne(Departement departement, int niveau) {
        this.departement = departement;
        this.niveau = niveau;
    }

    public Departement getDepartement() { return departement; }
    public int getNiveau() { return niveau; }
}
