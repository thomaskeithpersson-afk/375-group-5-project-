package ca.uregina.budgettracker.usecase;

import static ca.uregina.budgettracker.support.TestFixtures.FIXED_CLOCK;
import static ca.uregina.budgettracker.support.TestFixtures.money;
import static ca.uregina.budgettracker.support.TestFixtures.newController;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import ca.uregina.budgettracker.controller.BudgetController;
import ca.uregina.budgettracker.controller.CategorySummary;
import ca.uregina.budgettracker.controller.OperationResult;
import ca.uregina.budgettracker.model.BudgetStatus;
import ca.uregina.budgettracker.model.Expense;
import ca.uregina.budgettracker.repository.FileBudgetRepository;

/**
 * Use case testing. Each test follows the main flow or one alternate flow of a use
 * case written in TESTING.md, section 8, and drives the application through the
 * controller exactly as the window does, but without opening the window.
 */
@DisplayName("Use case testing")
class UseCaseTest {

    private BudgetController controller;

    @BeforeEach
    void setUp() {
        controller = newController();
    }

    // ---------------------------------------------- UC1 create a budget category

    @Test
    @DisplayName("UC1 main flow: the student creates a category with a limit")
    void uc1MainFlow() {
        OperationResult result = controller.createCategory("Groceries", "400");

        assertEquals(OperationResult.Kind.SUCCESS, result.getKind());
        assertEquals("Category Groceries created with a limit of $400.00.", result.getMessage());
        CategorySummary summary = controller.getSummaries().get(0);
        assertEquals("Groceries", summary.name());
        assertEquals(money("400.00"), summary.remaining());
        assertEquals(BudgetStatus.UNDER_LIMIT, summary.status());
    }

    @Test
    @DisplayName("UC1 alternate flow A1: the name is already used")
    void uc1DuplicateName() {
        controller.createCategory("Groceries", "400");
        OperationResult result = controller.createCategory("groceries", "200");

        assertEquals(OperationResult.Kind.ERROR, result.getKind());
        assertEquals(1, controller.getSummaries().size());
    }

    @Test
    @DisplayName("UC1 alternate flow A2: the limit is not valid")
    void uc1InvalidLimit() {
        OperationResult result = controller.createCategory("Rent", "-900");

        assertEquals(OperationResult.Kind.ERROR, result.getKind());
        assertTrue(controller.getSummaries().isEmpty());
    }

    // -------------------------------------------------- UC2 record an expense

    @Test
    @DisplayName("UC2 main flow: the student records an expense and sees the remaining funds")
    void uc2MainFlow() {
        controller.createCategory("Groceries", "400");

        OperationResult result = controller.recordExpense("62.40", "2026-12-01", "Groceries", "Superstore");

        assertEquals(OperationResult.Kind.SUCCESS, result.getKind());
        assertEquals("Expense of $62.40 recorded in Groceries. Groceries has $337.60 left.", result.getMessage());
        assertEquals(money("337.60"), controller.getSummaries().get(0).remaining());
    }

    @Test
    @DisplayName("UC2 alternate flow A1: the amount is not valid, so nothing is recorded")
    void uc2InvalidAmount() {
        controller.createCategory("Groceries", "400");

        OperationResult result = controller.recordExpense("twelve", "2026-12-01", "Groceries", "");

        assertEquals(OperationResult.Kind.ERROR, result.getKind());
        assertEquals("The amount must be a number.", result.getMessage());
        assertTrue(controller.listExpenses(null, "", "").expenses().isEmpty());
    }

    @Test
    @DisplayName("UC2 alternate flow A2: the expense brings the category near its limit")
    void uc2NearLimitWarning() {
        controller.createCategory("Entertainment", "50");

        OperationResult result = controller.recordExpense("42.00", "2026-12-02", "Entertainment", "Concert");

        assertEquals(OperationResult.Kind.WARNING, result.getKind());
        assertEquals("Expense of $42.00 recorded in Entertainment. Warning, Entertainment has used 84 percent"
                + " of its limit, with $8.00 left.", result.getMessage());
    }

    @Test
    @DisplayName("UC2 alternate flow A3: the expense puts the category over its limit")
    void uc2OverLimitWarning() {
        controller.createCategory("Entertainment", "50");
        controller.recordExpense("42.00", "2026-12-02", "Entertainment", "Concert");

        OperationResult result = controller.recordExpense("20.00", "2026-12-03", "Entertainment", "Movie");

        assertEquals(OperationResult.Kind.WARNING, result.getKind());
        assertEquals(BudgetStatus.OVER_LIMIT, result.getStatus());
        assertTrue(result.getMessage().endsWith("Warning, Entertainment is over its limit by $12.00."));
    }

    // ---------------------------------------------- UC3 edit or delete an expense

    @Test
    @DisplayName("UC3 main flow: the student corrects the amount of an expense")
    void uc3EditExpense() {
        controller.createCategory("Transport", "100");
        controller.recordExpense("30.00", "2026-12-01", "Transport", "Bus pass");
        int id = controller.listExpenses(null, "", "").expenses().get(0).getId();

        OperationResult result = controller.editExpense(id, "3.00", "2026-12-01", "Transport", "Bus fare");

        assertTrue(result.isSuccessful());
        assertEquals(money("97.00"), controller.getSummaries().get(0).remaining());
        assertEquals("Bus fare", controller.getExpense(id).orElseThrow().getDescription());
    }

    @Test
    @DisplayName("UC3 alternate flow A1: the student moves an expense to another category")
    void uc3MoveExpense() {
        controller.createCategory("Transport", "100");
        controller.createCategory("Groceries", "100");
        controller.recordExpense("30.00", "2026-12-01", "Transport", "");
        int id = controller.listExpenses(null, "", "").expenses().get(0).getId();

        controller.editExpense(id, "30.00", "2026-12-01", "Groceries", "");

        List<CategorySummary> summaries = controller.getSummaries();
        assertEquals(money("30.00"), summaries.get(0).spent(), "Groceries now holds the expense");
        assertEquals(money("0.00"), summaries.get(1).spent(), "Transport got its funds back");
    }

    @Test
    @DisplayName("UC3 alternate flow A2: the student deletes an expense and the funds are restored")
    void uc3DeleteExpense() {
        controller.createCategory("Transport", "100");
        controller.recordExpense("30.00", "2026-12-01", "Transport", "");
        int id = controller.listExpenses(null, "", "").expenses().get(0).getId();

        OperationResult result = controller.deleteExpense(id);

        assertTrue(result.isSuccessful());
        assertEquals(money("100.00"), controller.getSummaries().get(0).remaining());
        assertFalse(controller.getExpense(id).isPresent());
    }

    @Test
    @DisplayName("UC3 alternate flow A3: the expense no longer exists")
    void uc3MissingExpense() {
        assertFalse(controller.deleteExpense(99).isSuccessful());
        assertFalse(controller.editExpense(99, "1", "2026-12-01", "Transport", "").isSuccessful());
    }

    // --------------------------------------- UC4 view the summary and filter expenses

    @Test
    @DisplayName("UC4 main flow: the student filters expenses by category and date")
    void uc4FilterExpenses() {
        controller.createCategory("Groceries", "400");
        controller.createCategory("Transport", "100");
        controller.recordExpense("10.00", "2026-11-20", "Groceries", "");
        controller.recordExpense("20.00", "2026-12-01", "Groceries", "");
        controller.recordExpense("5.00", "2026-12-01", "Transport", "");

        List<Expense> groceriesInDecember = controller.listExpenses("Groceries", "2026-12-01", "2026-12-31").expenses();
        List<Expense> everything = controller.listExpenses(null, "", "").expenses();

        assertEquals(1, groceriesInDecember.size());
        assertEquals(money("20.00"), groceriesInDecember.get(0).getAmount());
        assertEquals(3, everything.size());
    }

    @Test
    @DisplayName("UC4 alternate flow A1: a filter date is not valid")
    void uc4InvalidFilter() {
        assertFalse(controller.listExpenses(null, "yesterday", "").isValid());
        assertFalse(controller.listExpenses(null, "2026-12-05", "2026-12-01").isValid());
    }

    // ------------------------------------------ UC5 close and reopen the application

    @Test
    @DisplayName("UC5 main flow: data is still there after the application is restarted")
    void uc5DataSurvivesRestart(@TempDir Path folder) {
        Path dataFile = folder.resolve("budget-data.txt");
        BudgetController firstSession = new BudgetController(new FileBudgetRepository(dataFile), FIXED_CLOCK);
        firstSession.createCategory("Groceries", "400");
        firstSession.recordExpense("62.40", "2026-12-01", "Groceries", "Milk, eggs & bread");

        BudgetController secondSession = new BudgetController(new FileBudgetRepository(dataFile), FIXED_CLOCK);

        CategorySummary summary = secondSession.getSummaries().get(0);
        assertEquals(money("337.60"), summary.remaining());
        assertEquals("Milk, eggs & bread",
                secondSession.listExpenses(null, "", "").expenses().get(0).getDescription());
    }
}
