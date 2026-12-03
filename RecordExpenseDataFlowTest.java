package ca.uregina.budgettracker.dataflow;

import static ca.uregina.budgettracker.support.TestFixtures.budgetWithCategory;
import static ca.uregina.budgettracker.support.TestFixtures.expense;
import static ca.uregina.budgettracker.support.TestFixtures.money;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ca.uregina.budgettracker.model.Budget;
import ca.uregina.budgettracker.model.BudgetStatus;
import ca.uregina.budgettracker.model.Category;
import ca.uregina.budgettracker.model.Expense;

/**
 * Data flow testing of {@link Budget#recordExpense(Expense)}.
 *
 * <p>The method has three variables: expense (defined at node 1), category (defined at
 * node 3) and amount (defined at node 5). TESTING.md, section 3, lists all 13
 * definition use pairs. The tests below satisfy the All DU Paths criterion, and the
 * comment on each test names the pairs it covers.</p>
 */
@DisplayName("Data flow testing of Budget.recordExpense")
class RecordExpenseDataFlowTest {

    private Budget budget;

    @BeforeEach
    void setUp() {
        budget = budgetWithCategory("Groceries", "100.00");
    }

    /** Covers expense (1, (1,2)). */
    @Test
    @DisplayName("DF1: expense is null, so its predicate use takes the true branch")
    void df1NullExpense() {
        assertThrows(IllegalArgumentException.class, () -> budget.recordExpense(null));
    }

    /** Covers expense (1, (1,3)), expense (1,3), expense (1,4) and category (3, (3,4)). */
    @Test
    @DisplayName("DF2: the category name read from expense finds no category")
    void df2CategoryUndefined() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> budget.recordExpense(expense("10.00", "Rent")));
        // The use of expense at node 4 is the category name in the message.
        assertTrue(error.getMessage().contains("Rent"));
    }

    /** Covers expense (1,5), category (3, (3,5)) and amount (5, (5,6)) with a zero amount. */
    @Test
    @DisplayName("DF3: amount is defined as zero, so its predicate use rejects it")
    void df3ZeroAmount() {
        assertThrows(IllegalArgumentException.class, () -> budget.recordExpense(expense("0.00", "Groceries")));
        assertEquals(money("0.00"), budget.getCategory("Groceries").orElseThrow().getSpent());
    }

    /** Covers the same pairs as DF3 with a negative amount, the other value that makes the predicate true. */
    @Test
    @DisplayName("DF4: amount is defined as negative, so its predicate use rejects it")
    void df4NegativeAmount() {
        assertThrows(IllegalArgumentException.class, () -> budget.recordExpense(expense("-5.00", "Groceries")));
        assertTrue(budget.getExpenses().isEmpty());
    }

    /**
     * Covers expense (1,7), category (3,7), category (3,8), amount (5, (5,7)) and amount (5,7).
     * Each use is checked: the amount added at node 7, the expense stored at node 7, and
     * the status read from the same category at node 8.
     */
    @Test
    @DisplayName("DF5: every definition reaches its computation uses on the success path")
    void df5AllComputationUses() {
        Expense input = new Expense(new BigDecimal("85.00"), LocalDate.of(2026, 12, 1), "groceries", "Weekly shop");

        BudgetStatus status = budget.recordExpense(input);

        Category category = budget.getCategory("Groceries").orElseThrow();
        assertEquals(money("85.00"), category.getSpent(), "amount (5,7): the amount was added to the category");
        Expense stored = budget.getExpenses().get(0);
        assertEquals(input.getAmount(), stored.getAmount(), "expense (1,7): the stored copy keeps its values");
        assertEquals(input.getDescription(), stored.getDescription());
        assertEquals(1, stored.getId(), "expense (1,7): the stored copy received a new id");
        assertEquals(BudgetStatus.NEAR_LIMIT, status, "category (3,8): status is read from the same category");
    }

    /** Covers the definition of nextExpenseId reaching its use on a second call. */
    @Test
    @DisplayName("DF6: ids keep increasing across calls")
    void df6IdsIncrease() {
        budget.recordExpense(expense("10.00", "Groceries"));
        budget.recordExpense(expense("10.00", "Groceries"));
        assertEquals(2, budget.getExpenses().get(1).getId());
    }
}
