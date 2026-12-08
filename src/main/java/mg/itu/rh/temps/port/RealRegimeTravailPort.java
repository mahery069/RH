package mg.itu.rh.temps.port;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.temps.model.EmployeRegime;
import mg.itu.rh.temps.model.JourFerie;
import mg.itu.rh.temps.model.PlanningException;
import mg.itu.rh.temps.model.RegimeJour;
import mg.itu.rh.temps.repository.*;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class RealRegimeTravailPort implements RegimeTravailPort {

    private final EmployeRegimeRepository employeRegimeRepo;
    private final RegimeJourRepository regimeJourRepo;
    private final JourFerieRepository jourFerieRepo;
    private final PlanningExceptionRepository planningExceptionRepo;

    @Override
    public Optional<RegimeInfo> regimeActif(Long idEmploye, LocalDate date) {
        Optional<EmployeRegime> employeRegime = employeRegimeRepo.trouverRegimeActif(idEmploye, date);

        return employeRegime.map(er -> new RegimeInfo(
                er.getRegime().getId(),
                er.getRegime().getCode(),
                er.getRegime().getLibelle(),
                er.getRegime().getHeuresParJour().doubleValue(),
                er.getRegime().getHeuresParSemaine().doubleValue(),
                er.getRegime().getToleranceRetardMinutes()
        ));
    }

    @Override
    public Optional<RegimeJour> horairesDuJour(Long idRegime, Integer jourSemaine) {
        return regimeJourRepo.findByRegimeId(idRegime).stream()
                .filter(rj -> rj.getJourSemaine().equals(jourSemaine))
                .findFirst();
    }

    @Override
    public boolean estJourTravaille(Long idEmploye, LocalDate date) {
        Optional<PlanningException> exception = planningExceptionRepo
                .findByEmployeIdAndDateBetween(idEmploye, date, date).stream()
                .findFirst();
        if (exception.isPresent()) {
            return exception.get().getType() == PlanningException.TypeException.TRAVAIL_SPECIAL
                    && exception.get().getHeureDebut() != null
                    && exception.get().getHeureFin() != null;
        }

        // Vérifier si c'est un jour férié
        if (jourFerieRepo.findByDate(date).isPresent()) {
            return false;
        }

        // Vérifier si le régime a des horaires pour ce jour
        Optional<RegimeInfo> regimeInfo = regimeActif(idEmploye, date);
        if (regimeInfo.isEmpty()) {
            return false;
        }

        Integer jourSemaine = date.getDayOfWeek().getValue(); // 1 = Lundi, 7 = Dimanche
        return horairesDuJour(regimeInfo.get().id(), jourSemaine).isPresent();
    }

    @Override
    public Double heuresTheoriques(Long idEmploye, LocalDate date) {
        // Si jour férié ou exception REPOS, 0 heures
        if (!estJourTravaille(idEmploye, date)) {
            return 0.0;
        }

        // Si exception TRAVAIL_SPECIAL, utiliser les horaires de l'exception
        Optional<PlanningException> exception = planningExceptionRepo
                .findByEmployeIdAndDateBetween(idEmploye, date, date).stream()
                .filter(pe -> pe.getType() == PlanningException.TypeException.TRAVAIL_SPECIAL)
                .findFirst();

        if (exception.isPresent() && exception.get().getHeureDebut() != null && exception.get().getHeureFin() != null) {
            return calculerDuree(exception.get().getHeureDebut(), exception.get().getHeureFin(), 0);
        }

        // Sinon, utiliser les horaires du régime
        Optional<RegimeInfo> regimeInfo = regimeActif(idEmploye, date);
        if (regimeInfo.isEmpty()) {
            return 0.0;
        }

        Integer jourSemaine = date.getDayOfWeek().getValue();
        Optional<RegimeJour> regimeJour = horairesDuJour(regimeInfo.get().id(), jourSemaine);

        if (regimeJour.isEmpty()) {
            return 0.0;
        }

        return calculerDuree(regimeJour.get().getHeureDebut(), regimeJour.get().getHeureFin(), regimeJour.get().getPauseMinutes());
    }

    @Override
    public Optional<java.time.LocalTime> heureFinTheorique(Long idEmploye, LocalDate date) {
        Optional<PlanningException> exception = planningExceptionRepo
                .findByEmployeIdAndDateBetween(idEmploye, date, date).stream().findFirst();
        if (exception.isPresent()) {
            PlanningException planning = exception.get();
            return planning.getType() == PlanningException.TypeException.TRAVAIL_SPECIAL
                    ? Optional.ofNullable(planning.getHeureFin()) : Optional.empty();
        }
        if (jourFerieRepo.findByDate(date).isPresent()) {
            return Optional.empty();
        }
        return regimeActif(idEmploye, date)
                .flatMap(regime -> horairesDuJour(regime.id(), date.getDayOfWeek().getValue()))
                .map(RegimeJour::getHeureFin);
    }

    private Double calculerDuree(java.time.LocalTime debut, java.time.LocalTime fin, Integer pauseMinutes) {
        long minutes = java.time.Duration.between(debut, fin).toMinutes();
        if (pauseMinutes != null) {
            minutes -= pauseMinutes;
        }
        return minutes / 60.0;
    }
}
