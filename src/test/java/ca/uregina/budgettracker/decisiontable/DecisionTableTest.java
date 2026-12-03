package ca.uregina.budgettracker.decisiontable;

import static ca.uregina.budgettracker.support.TestFixtures.budgetWithCategory;
import static ca.uregina.budgettracker.support.TestFixtures.newController;
import static ca.uregina.budgettracker.support.TestFixtures.spend;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import ca.uregina.budgettracker.controller.BudgetController;
import ca.uregina.budgettracker.controller.OperationResult;
import ca.uregina.budgettracker.model.Budget;
import ca.uregina.budgettracker.model.BudgetStatus;

/**
 * Decision table testing.
 *
 * <p>Table 1 covers the status rule in {@code Category.getStatus()}. Table 2 covers the
 * outcome of recording an expense in {@code BudgetController.recordExpense}. Both tables
 * are written out in TESTING.md, section 6, and every feasible rule has one test.</p>
 */
@DisplayName("Decision table testing")
class DecisionTableTest {

    /**
     * Table 1. Conditions: C1 spent is at least 80 percent of the limit, C2 spent is
     * more than the limit. Rule R4 (C1 false, C2 true) is impossible, because spending
     * more than the limit always means spending at least 80 percent of it.
     */
    @ParameterizedTest(name = "{0}: spent {1} of 100.00 gives {2}")
    @CsvSource({
        "R1 C1=F C2=F, 40.00,  UNDER_LIMIT",
        "R2 C1=T C2=F, 90.00,  NEAR_LIMIT",
        "R3 C1=T C2=T, 120.00, OVER_LIMIT"
    })
    @DisplayName("Table 1: category status")
    void statusTable(String rule, String spent, BudgetStatus expected) {
        Budget budget = budgetWithCategory("Groceries", "100.00");
        assertEquals(expected, spend(budget, "Groceries", spent).getStatus(), rule);
    }

    /**
     * Table 2. Conditions, checked in this order: C1 amount valid, C2 date valid,
     * C3 category exists, then the status the category reaches. A dash in TESTING.md
     * means "does not matter", because an earlier failed condition already decides the
     * outcome. The category Groceries has a limit of $100.00 and starts with $0.00 spent.
     */
    @ParameterizedTest(name = "{0}: expect {5}, message containing \"{6}\"")
    @CsvSource({
        "R1 amount invalid,                     abc,   2026-12-01, Groceries, 0.00,  ERROR,   must be a number",
        "R2 date invalid,                       10.00, 2026-13-01, Groceries, 0.00,  ERROR,   real date",
        "R3 category missing,                   10.00, 2026-12-01, Travel,    0.00,  ERROR,   does not exist",
        "R4 all valid and stays under limit,    10.00, 2026-12-01, Groceries, 10.00, SUCCESS, has $90.00 left",
        "R5 all valid and reaches near limit,   85.00, 2026-12-01, Groceries, 85.00, WARNING, 85 percent",
        "R6 all valid and goes over the limit, 130.00, 2026-12-01, Groceries, 130.00, WARNING, over its limit by $30.00"
    })
    @DisplayName("Table 2: outcome of recording an expense")
    void recordExpenseTable(String rule, String amount, String date, String category, String spentAfter,
                            OperationResult.Kind expectedKind, String expectedMessagePart) {
        BudgetController controller = newController();
        controller.createCategory("Groceries", "100.00");

        OperationResult result = controller.recordExpense(amount, date, category, "");

        assertEquals(expectedKind, result.getKind(), rule);
        assertTrue(result.getMessage().contains(expectedMessagePart), rule + " message was " + result.getMessage());
        assertEquals(spentAfter, controller.getSummaries().get(0).spent().toPlainString(), rule);
    }
}
