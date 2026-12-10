package mg.itu.rh.fournisseur.dto;

import java.util.List;

public record Proposition(OffreProforma retenue, ModeDecision mode, String explication,
                          boolean arbitrageDgRequis, List<ResultatOffre> classement) {}
