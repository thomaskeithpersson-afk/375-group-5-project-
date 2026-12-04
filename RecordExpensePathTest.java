package ca.uregina.budgettracker.pathtesting;

import static ca.uregina.budgettracker.support.TestFixtures.budgetWithCategory;
import static ca.uregina.budgettracker.support.TestFixtures.expense;
import static ca.uregina.budgettracker.support.TestFixtures.money;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ca.uregina.budgettracker.model.Budget;
import ca.uregina.budgettracker.model.BudgetStatus;

/**
 * Path testing of {@link Budget#recordExpense(ca.uregina.budgettracker.model.Expense)}.
 *
 * <p>The control flow graph of the method (see TESTING.md, section 2) has 9 nodes
 * (8 numbered nodes plus the exit), 11 edges and 3 decisions, so its cyclomatic
 * complexity is V(G) = 11 - 9 + 2 = 4.
 * The four tests below each follow one of the four linearly independent basis paths,
 * which together cover every node and every edge of the method.</p>
 */
@DisplayName("Path testing of Budget.recordExpense")
class RecordExpensePathTest {

    private Budget budget;

    @BeforeEach
    void setUp() {
        budget = budgetWithCategory("Groceries", "100.00");
    }

    @Test
    @DisplayName("P1: 1 -> 2, a missing expense is rejected")
    void path1MissingExpense() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> budget.recordExpense(null));
        assertEquals("An expense is required.", error.getMessage());
        assertTrue(budget.getExpenses().isEmpty());
    }

    @Test
    @DisplayName("P2: 1 -> 3 -> 4, an unknown category is rejected")
    void path2UnknownCategory() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> budget.recordExpense(expense("10.00", "Travel")));
        assertEquals("The category Travel does not exist.", error.getMessage());
        assertTrue(budget.getExpenses().isEmpty());
    }

    @Test
    @DisplayName("P3: 1 -> 3 -> 5 -> 6, an amount that is not positive is rejected")
    void path3AmountNotPositive() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> budget.recordExpense(expense("0.00", "Groceries")));
        assertEquals("The amount must be greater than zero.", error.getMessage());
        assertEquals(money("0.00"), budget.getCategory("Groceries").orElseThrow().getSpent());
    }

    @Test
    @DisplayName("P4: 1 -> 3 -> 5 -> 7 -> 8, a valid expense is recorded")
    void path4ValidExpense() {
        BudgetStatus status = budget.recordExpense(expense("25.00", "Groceries"));

        assertEquals(BudgetStatus.UNDER_LIMIT, status);
        assertEquals(1, budget.getExpenses().size());
        assertEquals(1, budget.getExpenses().get(0).getId());
        assertEquals(money("25.00"), budget.getCategory("Groceries").orElseThrow().getSpent());
    }
}
