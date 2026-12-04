package ca.uregina.budgettracker.integration;

import static ca.uregina.budgettracker.support.TestFixtures.TODAY;
import static ca.uregina.budgettracker.support.TestFixtures.expense;
import static ca.uregina.budgettracker.support.TestFixtures.money;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ca.uregina.budgettracker.model.Budget;
import ca.uregina.budgettracker.model.Category;
import ca.uregina.budgettracker.model.Expense;

/**
 * Integration step I1 (bottom up): the Budget class working together with Category and
 * Expense. These tests check that the running totals in each Category always match the
 * list of Expense objects held by the Budget, whatever sequence of changes is made.
 */
@DisplayName("Integration I1: Budget, Category and Expense")
class ModelIntegrationTest {

    private Budget budget;

    @BeforeEach
    void setUp() {
        budget = new Budget();
        budget.addCategory("Groceries", money("400.00"));
        budget.addCategory("Transport", money("100.00"));
    }

    private BigDecimal sumOfExpenses(String category) {
        return budget.getExpenses().stream()
                .filter(e -> e.getCategoryName().equalsIgnoreCase(category))
                .map(Expense::getAmount)
                .reduce(money("0.00"), BigDecimal::add);
    }

    private void assertTotalsMatchExpenses() {
        for (Category category : budget.getCategories()) {
            assertEquals(sumOfExpenses(category.getName()), category.getSpent(), category.getName());
        }
    }

    @Test
    @DisplayName("Totals match the expenses after adds, edits, moves and deletes")
    void totalsStayConsistent() {
        budget.recordExpense(expense("10.00", "Groceries"));
        budget.recordExpense(expense("20.00", "Groceries"));
        budget.recordExpense(expense("5.50", "Transport"));
        budget.editExpense(2, expense("25.00", "Transport"));
        budget.deleteExpense(1);
        budget.recordExpense(expense("0.10", "Groceries"));
        budget.recordExpense(expense("0.20", "Groceries"));

        assertTotalsMatchExpenses();
        assertEquals(money("0.30"), budget.getCategory("Groceries").orElseThrow().getSpent(),
                "0.10 + 0.20 is exactly 0.30 with BigDecimal (deficiency D2.2)");
    }

    @Test
    @DisplayName("Deleting a category deletes its expenses but not those of other categories")
    void deleteCategoryRemovesOnlyItsExpenses() {
        budget.recordExpense(expense("10.00", "Groceries"));
        budget.recordExpense(expense("5.00", "Transport"));

        assertEquals(1, budget.deleteCategory("Groceries"));

        assertEquals(1, budget.getExpenses().size());
        assertEquals("Transport", budget.getExpenses().get(0).getCategoryName());
        assertTotalsMatchExpenses();
    }

    @Test
    @DisplayName("A failed edit leaves both categories unchanged")
    void failedEditChangesNothing() {
        budget.recordExpense(expense("10.00", "Groceries"));

        assertThrows(IllegalArgumentException.class, () -> budget.editExpense(1, expense("10.00", "Travel")));
        assertThrows(IllegalArgumentException.class, () -> budget.editExpense(1, expense("-1.00", "Transport")));
        assertThrows(IllegalArgumentException.class, () -> budget.editExpense(1, null));
        assertThrows(IllegalArgumentException.class, () -> budget.editExpense(42, expense("1.00", "Transport")));

        assertEquals(money("10.00"), budget.getCategory("Groceries").orElseThrow().getSpent());
        assertEquals(money("0.00"), budget.getCategory("Transport").orElseThrow().getSpent());
    }

    @Test
    @DisplayName("Filtering returns matching expenses sorted by date")
    void findExpensesFiltersAndSorts() {
        budget.recordExpense(new Expense(new BigDecimal("3.00"), TODAY, "Groceries", ""));
        budget.recordExpense(new Expense(new BigDecimal("1.00"), LocalDate.of(2026, 11, 1), "Groceries", ""));
        budget.recordExpense(new Expense(new BigDecimal("2.00"), LocalDate.of(2026, 11, 15), "Transport", ""));

        List<Expense> all = budget.findExpenses(null, null, null);
        List<Expense> groceries = budget.findExpenses("groceries", null, null);
        List<Expense> november = budget.findExpenses(null, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30));

        assertEquals(List.of(money("1.00"), money("2.00"), money("3.00")),
                all.stream().map(Expense::getAmount).toList());
        assertEquals(2, groceries.size());
        assertEquals(2, november.size());
        assertTrue(budget.findExpenses("Rent", null, null).isEmpty());
    }

    @Test
    @DisplayName("Duplicate category names are refused without regard to case")
    void duplicateCategoryRefused() {
        assertThrows(IllegalArgumentException.class, () -> budget.addCategory("GROCERIES", money("1.00")));
        assertEquals(2, budget.getCategories().size());
    }
}
