package mg.itu.rh.socle.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.socle.model.Budget;
import mg.itu.rh.socle.port.BudgetPort;
import mg.itu.rh.socle.repository.BudgetRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class BudgetPortImpl implements BudgetPort {

    private final BudgetRepository budgetRepository;

    @Override
    public BigDecimal getBudgetDisponible(Long idCentreCout, Integer annee) {
        Optional<Budget> budget = budgetRepository.findByCentreCoutIdAndAnnee(idCentreCout, java.time.Year.of(annee));
        if (budget.isEmpty()) {
            return BigDecimal.ZERO;
        }
        Budget b = budget.get();
        BigDecimal alloue = b.getMontantAlloue() != null ? b.getMontantAlloue() : BigDecimal.ZERO;
        BigDecimal engage = b.getMontantEngage() != null ? b.getMontantEngage() : BigDecimal.ZERO;
        BigDecimal consomme = b.getMontantConsomme() != null ? b.getMontantConsomme() : BigDecimal.ZERO;
        return alloue.subtract(engage).subtract(consomme);
    }

    @Override
    public BigDecimal getBudgetAlloue(Long idCentreCout, Integer annee) {
        Optional<Budget> budget = budgetRepository.findByCentreCoutIdAndAnnee(idCentreCout, java.time.Year.of(annee));
        return budget.map(b -> b.getMontantAlloue() != null ? b.getMontantAlloue() : BigDecimal.ZERO)
                .orElse(BigDecimal.ZERO);
    }

    @Override
    public BigDecimal getMontantEngage(Long idCentreCout, Integer annee) {
        Optional<Budget> budget = budgetRepository.findByCentreCoutIdAndAnnee(idCentreCout, java.time.Year.of(annee));
        return budget.map(b -> b.getMontantEngage() != null ? b.getMontantEngage() : BigDecimal.ZERO)
                .orElse(BigDecimal.ZERO);
    }

    @Override
    public BigDecimal getMontantConsomme(Long idCentreCout, Integer annee) {
        Optional<Budget> budget = budgetRepository.findByCentreCoutIdAndAnnee(idCentreCout, java.time.Year.of(annee));
        return budget.map(b -> b.getMontantConsomme() != null ? b.getMontantConsomme() : BigDecimal.ZERO)
                .orElse(BigDecimal.ZERO);
    }

    @Override
    public boolean verifierDisponibilite(Long idCentreCout, Integer annee, BigDecimal montant) {
        BigDecimal disponible = getBudgetDisponible(idCentreCout, annee);
        return disponible.compareTo(montant) >= 0;
    }

    @Override
    @Transactional
    public void reserverBudget(Long idCentreCout, Integer annee, BigDecimal montant) {
        Budget budget = budgetRepository.findByCentreCoutIdAndAnnee(idCentreCout, java.time.Year.of(annee))
                .orElseThrow(() -> new IllegalArgumentException("Budget non trouvé pour ce centre de coût et cette année"));
        
        BigDecimal engageActuel = budget.getMontantEngage() != null ? budget.getMontantEngage() : BigDecimal.ZERO;
        budget.setMontantEngage(engageActuel.add(montant));
        
        budgetRepository.save(budget);
    }

    @Override
    @Transactional
    public void consommerBudget(Long idCentreCout, Integer annee, BigDecimal montant) {
        Budget budget = budgetRepository.findByCentreCoutIdAndAnnee(idCentreCout, java.time.Year.of(annee))
                .orElseThrow(() -> new IllegalArgumentException("Budget non trouvé pour ce centre de coût et cette année"));
        
        // Libérer l'engagement
        BigDecimal engageActuel = budget.getMontantEngage() != null ? budget.getMontantEngage() : BigDecimal.ZERO;
        budget.setMontantEngage(engageActuel.subtract(montant));
        
        // Consommer le budget
        BigDecimal consommeActuel = budget.getMontantConsomme() != null ? budget.getMontantConsomme() : BigDecimal.ZERO;
        budget.setMontantConsomme(consommeActuel.add(montant));
        
        budgetRepository.save(budget);
    }

    @Override
    @Transactional
    public void libererReservation(Long idCentreCout, Integer annee, BigDecimal montant) {
        Budget budget = budgetRepository.findByCentreCoutIdAndAnnee(idCentreCout, java.time.Year.of(annee))
                .orElseThrow(() -> new IllegalArgumentException("Budget non trouvé pour ce centre de coût et cette année"));
        
        BigDecimal engageActuel = budget.getMontantEngage() != null ? budget.getMontantEngage() : BigDecimal.ZERO;
        budget.setMontantEngage(engageActuel.subtract(montant));
        
        budgetRepository.save(budget);
    }
}
