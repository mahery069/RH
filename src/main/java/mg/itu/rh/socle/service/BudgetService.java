package mg.itu.rh.socle.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.socle.model.Budget;
import mg.itu.rh.socle.model.CentreCout;
import mg.itu.rh.socle.repository.BudgetRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Year;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class BudgetService {

    private final BudgetRepository repository;

    @Transactional
    public Budget creerOuMettreAJourBudget(CentreCout centreCout, Year annee, BigDecimal montantAlloue) {
        Optional<Budget> opt = repository.findByCentreCoutAndAnnee(centreCout, annee);

        Budget budget;
        if (opt.isEmpty()) {
            budget = new Budget();
            budget.setCentreCout(centreCout);
            budget.setAnnee(annee);
            budget.setMontantAlloue(montantAlloue);
            budget.setMontantEngage(BigDecimal.ZERO);
            budget.setMontantConsomme(BigDecimal.ZERO);
            budget.setActif(true);
        } else {
            budget = opt.get();
            budget.setMontantAlloue(montantAlloue);
        }

        return repository.save(budget);
    }

    @Transactional
    public void engagerMontant(Budget budget, BigDecimal montant) {
        budget.setMontantEngage(budget.getMontantEngage().add(montant));
        repository.save(budget);
    }

    @Transactional
    public void consommerMontant(Budget budget, BigDecimal montant) {
        budget.setMontantConsomme(budget.getMontantConsomme().add(montant));
        repository.save(budget);
    }

    @Transactional
    public void libererEngagement(Budget budget, BigDecimal montant) {
        BigDecimal nouvelEngage = budget.getMontantEngage().subtract(montant);
        budget.setMontantEngage(nouvelEngage.max(BigDecimal.ZERO));
        repository.save(budget);
    }

    public Optional<Budget> trouverBudget(CentreCout centreCout, Year annee) {
        return repository.findByCentreCoutAndAnnee(centreCout, annee);
    }

    public boolean verifierDisponibilite(Budget budget, BigDecimal montant) {
        return budget.getMontantDisponible().compareTo(montant) >= 0;
    }
}
