package mg.itu.rh.socle.service;

import mg.itu.rh.socle.model.Budget;
import mg.itu.rh.socle.repository.BudgetRepository;
import mg.itu.rh.socle.port.BudgetPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BudgetPortImplTest {

    @Mock
    private BudgetRepository budgetRepository;

    @InjectMocks
    private BudgetPortImpl budgetPort;

    @Test
    void testGetBudgetDisponible() {
        Budget budget = new Budget();
        budget.setMontantAlloue(BigDecimal.valueOf(1000000));
        budget.setMontantEngage(BigDecimal.valueOf(200000));
        budget.setMontantConsomme(BigDecimal.valueOf(100000));

        when(budgetRepository.findByCentreCoutIdAndAnnee(1L, java.time.Year.of(2026)))
                .thenReturn(Optional.of(budget));

        BigDecimal disponible = budgetPort.getBudgetDisponible(1L, 2026);

        assertEquals(BigDecimal.valueOf(700000), disponible);
    }

    @Test
    void testGetBudgetDisponible_SansBudget() {
        when(budgetRepository.findByCentreCoutIdAndAnnee(1L, java.time.Year.of(2026)))
                .thenReturn(Optional.empty());

        BigDecimal disponible = budgetPort.getBudgetDisponible(1L, 2026);

        assertEquals(BigDecimal.ZERO, disponible);
    }

    @Test
    void testVerifierDisponibilite_Suffisant() {
        when(budgetRepository.findByCentreCoutIdAndAnnee(1L, java.time.Year.of(2026)))
                .thenReturn(Optional.empty());

        boolean disponible = budgetPort.verifierDisponibilite(1L, 2026, BigDecimal.ZERO);

        assertTrue(disponible);
    }

    @Test
    void testReserverBudget() {
        Budget budget = new Budget();
        budget.setMontantEngage(BigDecimal.valueOf(100000));

        when(budgetRepository.findByCentreCoutIdAndAnnee(1L, java.time.Year.of(2026)))
                .thenReturn(Optional.of(budget));
        when(budgetRepository.save(any(Budget.class))).thenAnswer(invocation -> invocation.getArgument(0));

        budgetPort.reserverBudget(1L, 2026, BigDecimal.valueOf(50000));

        assertEquals(BigDecimal.valueOf(150000), budget.getMontantEngage());
        verify(budgetRepository, times(1)).save(budget);
    }

    @Test
    void testReserverBudget_BudgetNonTrouve() {
        when(budgetRepository.findByCentreCoutIdAndAnnee(1L, java.time.Year.of(2026)))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> 
                budgetPort.reserverBudget(1L, 2026, BigDecimal.valueOf(50000)));
    }
}
