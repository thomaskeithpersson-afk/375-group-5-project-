package ca.uregina.budgettracker.unit;

import static ca.uregina.budgettracker.support.TestFixtures.TODAY;
import static ca.uregina.budgettracker.support.TestFixtures.money;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ca.uregina.budgettracker.model.Budget;
import ca.uregina.budgettracker.model.BudgetStatus;
import ca.uregina.budgettracker.model.Category;
import ca.uregina.budgettracker.model.Expense;
import ca.uregina.budgettracker.model.Money;

/**
 * Unit tests for the small model classes. These were written first, following test
 * driven development, before each class was implemented.
 */
@DisplayName("Unit tests of the model classes")
class ModelUnitTest {

    @Test
    @DisplayName("A new category has nothing spent and the full limit remaining")
    void newCategory() {
        Category category = new Category("  Rent  ", money("900"));
        assertEquals("Rent", category.getName());
        assertEquals(money("0.00"), category.getSpent());
        assertEquals(money("900.00"), category.getRemaining());
        assertEquals(0, category.getPercentUsed());
        assertEquals(BudgetStatus.UNDER_LIMIT, category.getStatus());
    }

    @Test
    @DisplayName("A category needs a name and a positive limit")
    void categoryRejectsBadValues() {
        assertThrows(IllegalArgumentException.class, () -> new Category(null, money("1")));
        assertThrows(IllegalArgumentException.class, () -> new Category(" ", money("1")));
        assertThrows(IllegalArgumentException.class, () -> new Category("Rent", null));
        assertThrows(IllegalArgumentException.class, () -> new Category("Rent", money("0")));
        assertThrows(IllegalArgumentException.class, () -> new Category("Rent", money("-1")));
    }

    @Test
    @DisplayName("Remaining funds become negative when a category is over its limit")
    void remainingCanBeNegative() {
        Budget budget = new Budget();
        budget.addCategory("Fun", money("50"));
        budget.recordExpense(new Expense(new BigDecimal("75.00"), TODAY, "Fun", ""));
        Category fun = budget.getCategory("Fun").orElseThrow();
        assertEquals(money("-25.00"), fun.getRemaining());
        assertEquals(150, fun.getPercentUsed());
        assertTrue(fun.toString().contains("Over limit"));
    }

    @Test
    @DisplayName("Money values always have two decimal places and format with a dollar sign")
    void moneyHelper() {
        assertEquals("12.50", Money.of("12.5").toPlainString());
        assertEquals("0.01", Money.of(new BigDecimal("0.005")).toPlainString());
        assertEquals("$1000000.00", Money.format(new BigDecimal("1000000")));
        assertEquals("-$3.00", Money.format(new BigDecimal("-3")));
        assertThrows(IllegalArgumentException.class, () -> Money.of((BigDecimal) null));
    }

    @Test
    @DisplayName("An expense needs an amount, a date and a category, but not a description")
    void expenseRequiredValues() {
        assertThrows(IllegalArgumentException.class, () -> new Expense(null, TODAY, "Rent", ""));
        assertThrows(IllegalArgumentException.class, () -> new Expense(BigDecimal.ONE, null, "Rent", ""));
        assertThrows(IllegalArgumentException.class, () -> new Expense(BigDecimal.ONE, TODAY, null, ""));
        Expense expense = new Expense(BigDecimal.ONE, TODAY, " Rent ", null);
        assertEquals("", expense.getDescription());
        assertEquals("Rent", expense.getCategoryName());
        assertEquals(Expense.UNSAVED_ID, expense.getId());
    }

    @Test
    @DisplayName("Expenses with the same values are equal")
    void expenseEquality() {
        Expense a = new Expense(new BigDecimal("5"), TODAY, "Rent", "x");
        Expense b = new Expense(new BigDecimal("5.00"), TODAY, "Rent", "x");
        Expense c = new Expense(new BigDecimal("6"), TODAY, "Rent", "x");
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, c);
        assertNotEquals(a, "not an expense");
        assertEquals(a, a);
        assertTrue(a.toString().contains("$5.00"));
        assertTrue(a.toString().contains("(x)"));
        assertFalse(new Expense(new BigDecimal("5"), TODAY, "Rent", "").toString().contains("("));
    }

    @Test
    @DisplayName("Every status has a readable label")
    void statusLabels() {
        assertEquals("Under limit", BudgetStatus.UNDER_LIMIT.getLabel());
        assertEquals("Near limit", BudgetStatus.NEAR_LIMIT.getLabel());
        assertEquals("Over limit", BudgetStatus.OVER_LIMIT.getLabel());
        assertEquals(new BigDecimal("0.80"), BudgetStatus.NEAR_LIMIT_THRESHOLD);
    }

    @Test
    @DisplayName("Looking up a missing or null category gives an empty result")
    void missingCategoryLookup() {
        Budget budget = new Budget();
        assertFalse(budget.getCategory(null).isPresent());
        assertFalse(budget.getCategory("Rent").isPresent());
        assertThrows(IllegalArgumentException.class, () -> budget.changeLimit("Rent", money("1")));
        assertThrows(IllegalArgumentException.class, () -> budget.deleteCategory("Rent"));
        assertThrows(IllegalArgumentException.class, () -> budget.deleteExpense(1));
        assertThrows(UnsupportedOperationException.class, () -> budget.getExpenses().clear());
    }
}
