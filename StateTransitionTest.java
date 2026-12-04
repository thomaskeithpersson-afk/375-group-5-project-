package ca.uregina.budgettracker.statetransition;

import static ca.uregina.budgettracker.support.TestFixtures.budgetWithCategory;
import static ca.uregina.budgettracker.support.TestFixtures.expense;
import static ca.uregina.budgettracker.support.TestFixtures.money;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ca.uregina.budgettracker.model.Budget;
import ca.uregina.budgettracker.model.BudgetStatus;
import ca.uregina.budgettracker.model.Category;
import ca.uregina.budgettracker.model.Expense;

/**
 * State transition testing of a budget category.
 *
 * <p>A category is always in one of three states: Under Limit (U), Near Limit (N) or
 * Over Limit (O). The events that move it between states are adding an expense,
 * deleting an expense, editing an expense, and changing the limit. TESTING.md,
 * section 7, shows the state diagram and the transition table. Every transition T1 to
 * T14 has one test, which gives full transition (0 switch) coverage, and the last test
 * follows one long sequence through every state.</p>
 *
 * <p>Every test uses the category Groceries with a limit of $100.00, so the near limit
 * boundary is $80.00.</p>
 */
@DisplayName("State transition testing of a budget category")
class StateTransitionTest {

    private Budget budget;

    @BeforeEach
    void setUp() {
        budget = budgetWithCategory("Groceries", "100.00");
    }

    // ----------------------------------------------------------------- helpers

    private BudgetStatus status() {
        return category().getStatus();
    }

    private Category category() {
        return budget.getCategory("Groceries").orElseThrow();
    }

    private BudgetStatus add(String amount) {
        return budget.recordExpense(expense(amount, "Groceries"));
    }

    private int lastId() {
        List<Expense> expenses = budget.getExpenses();
        return expenses.get(expenses.size() - 1).getId();
    }

    /** Puts the category into the starting state for a test and checks it got there. */
    private void startIn(BudgetStatus state, String spent) {
        if (!"0.00".equals(spent)) {
            add(spent);
        }
        assertEquals(state, status(), "the test did not reach its starting state");
    }

    // ------------------------------------------------------- add an expense

    @Test
    @DisplayName("T1: U, add expense staying under 80 percent, stays U")
    void t1UnderToUnderOnAdd() {
        startIn(BudgetStatus.UNDER_LIMIT, "0.00");
        assertEquals(BudgetStatus.UNDER_LIMIT, add("30.00"));
    }

    @Test
    @DisplayName("T2: U, add expense reaching 80 percent, goes to N")
    void t2UnderToNearOnAdd() {
        startIn(BudgetStatus.UNDER_LIMIT, "50.00");
        assertEquals(BudgetStatus.NEAR_LIMIT, add("30.00"));
    }

    @Test
    @DisplayName("T3: U, add expense passing the limit, goes straight to O")
    void t3UnderToOverOnAdd() {
        startIn(BudgetStatus.UNDER_LIMIT, "10.00");
        assertEquals(BudgetStatus.OVER_LIMIT, add("95.00"));
    }

    @Test
    @DisplayName("T4: N, add expense staying within the limit, stays N")
    void t4NearToNearOnAdd() {
        startIn(BudgetStatus.NEAR_LIMIT, "85.00");
        assertEquals(BudgetStatus.NEAR_LIMIT, add("15.00"));
    }

    @Test
    @DisplayName("T5: N, add expense passing the limit, goes to O")
    void t5NearToOverOnAdd() {
        startIn(BudgetStatus.NEAR_LIMIT, "90.00");
        assertEquals(BudgetStatus.OVER_LIMIT, add("10.01"));
    }

    @Test
    @DisplayName("T6: O, add expense, stays O")
    void t6OverToOverOnAdd() {
        startIn(BudgetStatus.OVER_LIMIT, "120.00");
        assertEquals(BudgetStatus.OVER_LIMIT, add("5.00"));
    }

    // ---------------------------------------------------- delete an expense

    @Test
    @DisplayName("T7: O, delete expense dropping to between 80 and 100 percent, goes to N")
    void t7OverToNearOnDelete() {
        add("90.00");
        add("20.00");
        assertEquals(BudgetStatus.OVER_LIMIT, status());
        assertEquals(BudgetStatus.NEAR_LIMIT, budget.deleteExpense(lastId()));
    }

    @Test
    @DisplayName("T8: O, delete expense dropping under 80 percent, goes to U")
    void t8OverToUnderOnDelete() {
        add("30.00");
        add("90.00");
        assertEquals(BudgetStatus.OVER_LIMIT, status());
        assertEquals(BudgetStatus.UNDER_LIMIT, budget.deleteExpense(lastId()));
    }

    @Test
    @DisplayName("T9: N, delete expense dropping under 80 percent, goes to U")
    void t9NearToUnderOnDelete() {
        add("60.00");
        add("25.00");
        assertEquals(BudgetStatus.NEAR_LIMIT, status());
        assertEquals(BudgetStatus.UNDER_LIMIT, budget.deleteExpense(lastId()));
    }

    @Test
    @DisplayName("T10: U, delete expense, stays U and the funds are restored")
    void t10UnderToUnderOnDelete() {
        add("20.00");
        add("30.00");
        assertEquals(BudgetStatus.UNDER_LIMIT, budget.deleteExpense(lastId()));
        assertEquals(money("80.00"), category().getRemaining());
    }

    // ------------------------------------------------------ edit an expense

    @Test
    @DisplayName("T11: N, edit expense to a larger amount, goes to O")
    void t11NearToOverOnEdit() {
        add("85.00");
        assertEquals(BudgetStatus.NEAR_LIMIT, status());
        assertEquals(BudgetStatus.OVER_LIMIT, budget.editExpense(lastId(), expense("110.00", "Groceries")));
    }

    @Test
    @DisplayName("T12: O, edit expense to a smaller amount, goes to U")
    void t12OverToUnderOnEdit() {
        add("140.00");
        assertEquals(BudgetStatus.UNDER_LIMIT, budget.editExpense(lastId(), expense("40.00", "Groceries")));
    }

    // ---------------------------------------------------- change the limit

    @Test
    @DisplayName("T13: O, raise the limit, goes to U")
    void t13OverToUnderOnRaiseLimit() {
        startIn(BudgetStatus.OVER_LIMIT, "120.00");
        assertEquals(BudgetStatus.UNDER_LIMIT, budget.changeLimit("Groceries", money("200.00")));
    }

    @Test
    @DisplayName("T14: U, lower the limit, goes to N")
    void t14UnderToNearOnLowerLimit() {
        startIn(BudgetStatus.UNDER_LIMIT, "45.00");
        assertEquals(BudgetStatus.NEAR_LIMIT, budget.changeLimit("Groceries", money("50.00")));
    }

    // ------------------------------------------------------------ sequence

    @Test
    @DisplayName("Sequence: U -> N -> O -> N -> U visits every state and returns")
    void fullSequence() {
        assertEquals(BudgetStatus.UNDER_LIMIT, status());
        assertEquals(BudgetStatus.UNDER_LIMIT, add("40.00"));
        int firstId = lastId();
        assertEquals(BudgetStatus.NEAR_LIMIT, add("45.00"));
        assertEquals(BudgetStatus.OVER_LIMIT, add("30.00"));
        int lastId = lastId();
        assertEquals(BudgetStatus.NEAR_LIMIT, budget.deleteExpense(lastId));
        assertEquals(BudgetStatus.UNDER_LIMIT, budget.deleteExpense(firstId));
        assertEquals(money("45.00"), category().getSpent());
    }
}
