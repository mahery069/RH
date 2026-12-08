package mg.itu.rh.temps.dto;

import java.time.YearMonth;

public record ControleClotureTemps(YearMonth periode, int anomaliesOuvertes,
                                   int sessionsOuvertes, int pointagesAConfirmer) {

    public boolean peutCloturer() {
        return anomaliesOuvertes == 0 && sessionsOuvertes == 0 && pointagesAConfirmer == 0;
    }
}
