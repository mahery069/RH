package mg.itu.rh.conge.port;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.conge.model.Absence;
import mg.itu.rh.conge.repository.AbsenceRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RealAbsencePort implements AbsencePort {

    private final AbsenceRepository absenceRepo;

    @Override
    public boolean estAbsent(Long idEmploye, LocalDate date) {
        return absenceRepo.findByEmployeIdOrderByDateDebutDesc(idEmploye).stream()
                .anyMatch(a -> !date.isBefore(a.getDateDebut()) && !date.isAfter(a.getDateFin()));
    }

    @Override
    public boolean estAbsentSurPeriode(Long idEmploye, LocalDate debut, LocalDate fin) {
        return absenceRepo.findByEmployeIdOrderByDateDebutDesc(idEmploye).stream()
                .anyMatch(a -> periodesChevauchent(debut, fin, a.getDateDebut(), a.getDateFin()));
    }

    @Override
    public List<Absence> absencesSurPeriode(Long idEmploye, LocalDate debut, LocalDate fin) {
        return absenceRepo.findByEmployeIdOrderByDateDebutDesc(idEmploye).stream()
                .filter(a -> periodesChevauchent(debut, fin, a.getDateDebut(), a.getDateFin()))
                .toList();
    }

    @Override
    public Double joursAbsence(Long idEmploye, LocalDate debut, LocalDate fin) {
        return absencesSurPeriode(idEmploye, debut, fin).stream()
                .mapToDouble(a -> a.getNbJours().doubleValue())
                .sum();
    }

    private boolean periodesChevauchent(LocalDate debut1, LocalDate fin1, LocalDate debut2, LocalDate fin2) {
        return !debut1.isAfter(fin2) && !fin1.isBefore(debut2);
    }
}
