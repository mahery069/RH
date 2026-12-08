package mg.itu.rh.conge.dto;

import java.math.BigDecimal;
import java.util.List;

public record SimulationConge(BigDecimal nbJours, BigDecimal soldeAvant, BigDecimal soldeApres,
                              boolean chevauchement, int tauxPresenceMinEquipe,
                              String decisionPrevue, List<String> motifs) {
}
