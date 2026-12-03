package ca.uregina.budgettracker.integration;

import static ca.uregina.budgettracker.support.TestFixtures.FIXED_CLOCK;
import static ca.uregina.budgettracker.support.TestFixtures.money;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import ca.uregina.budgettracker.controller.BudgetController;
import ca.uregina.budgettracker.controller.OperationResult;
import ca.uregina.budgettracker.model.Budget;
import ca.uregina.budgettracker.repository.FileBudgetRepository;
import ca.uregina.budgettracker.repository.InMemoryBudgetRepository;
import ca.uregina.budgettracker.repository.RepositoryException;
import ca.uregina.budgettracker.support.TestFixtures.FailingRepository;

/**
 * Integration steps I3 and I4 (bottom up): the controller combined with the input
 * validator and the model, first with the in memory repository (I3) and then with the
 * real file repository (I4). The order of integration is shown in TESTING.md, section 9.
 */
@DisplayName("Integration I3 and I4: controller, validator, model and repository")
class ControllerIntegrationTest {

    @TempDir
    Path folder;

    @Test
    @DisplayName("I3: every successful change is saved, and rejected input is not")
    void everyChangeIsSaved() {
        InMemoryBudgetRepository repository = new InMemoryBudgetRepository();
        BudgetController controller = new BudgetController(repository, FIXED_CLOCK);

        controller.createCategory("Groceries", "400");
        controller.recordExpense("10.00", "2026-12-01", "Groceries", "");
        controller.recordExpense("not a number", "2026-12-01", "Groceries", "");
        controller.changeLimit("Groceries", "500");

        assertEquals(3, repository.getSaveCount());
    }

    @Test
    @DisplayName("I3: the controller loads the budget that is already in the repository")
    void controllerLoadsExistingBudget() {
        Budget existing = new Budget();
        existing.addCategory("Rent", money("900.00"));

        BudgetController controller = new BudgetController(new InMemoryBudgetRepository(existing), FIXED_CLOCK);

        assertEquals(List.of("Rent"), controller.getCategoryNames());
    }

    @Test
    @DisplayName("I3: a failed save is reported to the user instead of crashing")
    void failedSaveIsReported() {
        BudgetController controller = new BudgetController(new FailingRepository(), FIXED_CLOCK);

        OperationResult result = controller.createCategory("Groceries", "400");

        assertEquals(OperationResult.Kind.ERROR, result.getKind());
        assertTrue(result.getMessage().contains("could not be saved"), result.getMessage());
    }

    @Test
    @DisplayName("I3: changing and deleting categories through the controller keeps the data consistent")
    void categoryLifecycle() {
        BudgetController controller = new BudgetController(new InMemoryBudgetRepository(), FIXED_CLOCK);
        controller.createCategory("Groceries", "100");
        controller.recordExpense("50.00", "2026-12-01", "Groceries", "");
        controller.recordExpense("10.00", "2026-12-01", "Groceries", "");

        OperationResult lowered = controller.changeLimit("Groceries", "60");
        OperationResult invalidLimit = controller.changeLimit("Groceries", "0");
        OperationResult unknown = controller.changeLimit("Travel", "60");
        OperationResult deleted = controller.deleteCategory("Groceries");

        assertEquals(OperationResult.Kind.WARNING, lowered.getKind());
        assertEquals(OperationResult.Kind.ERROR, invalidLimit.getKind());
        assertEquals(OperationResult.Kind.ERROR, unknown.getKind());
        assertEquals("Category Groceries deleted along with 2 expenses.", deleted.getMessage());
        assertTrue(controller.getSummaries().isEmpty());
        assertTrue(controller.listExpenses(null, "", "").expenses().isEmpty());
        assertEquals(OperationResult.Kind.ERROR, controller.deleteCategory("Groceries").getKind());
    }

    @Test
    @DisplayName("I4: a full session through the controller is written to the real data file")
    void fullStackWithFile() throws IOException {
        Path dataFile = folder.resolve("budget-data.txt");
        BudgetController controller = new BudgetController(new FileBudgetRepository(dataFile), FIXED_CLOCK);

        controller.createCategory("Groceries", "400");
        controller.recordExpense("62.40", "2026-12-01", "Groceries", "Superstore");

        List<String> lines = Files.readAllLines(dataFile);
        assertTrue(lines.contains("CATEGORY,Groceries,400.00"), lines.toString());
        assertTrue(lines.contains("EXPENSE,62.40,2026-12-01,Groceries,Superstore"), lines.toString());
    }

    @Test
    @DisplayName("I4: a damaged data file stops the controller from starting with wrong data")
    void damagedFileStopsStartup() throws IOException {
        Path dataFile = folder.resolve("budget-data.txt");
        Files.writeString(dataFile, "CATEGORY,Groceries,-5\n");

        assertThrows(RepositoryException.class,
                () -> new BudgetController(new FileBudgetRepository(dataFile), FIXED_CLOCK));
    }
}
