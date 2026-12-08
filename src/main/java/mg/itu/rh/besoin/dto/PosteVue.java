package mg.itu.rh.besoin.dto;

import mg.itu.rh.besoin.model.Poste;

/** Un poste avec ses places calculees (jamais stockees). */
public class PosteVue {
    private final Poste poste;
    private final long placesOccupees;
    private final long placesVacantes;

    public PosteVue(Poste poste, long placesOccupees, long placesVacantes) {
        this.poste = poste;
        this.placesOccupees = placesOccupees;
        this.placesVacantes = placesVacantes;
    }

    public Poste getPoste() { return poste; }
    public long getPlacesOccupees() { return placesOccupees; }
    public long getPlacesVacantes() { return placesVacantes; }
}
