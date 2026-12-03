package ca.uregina.budgettracker.integration;

import static ca.uregina.budgettracker.support.TestFixtures.TODAY;
import static ca.uregina.budgettracker.support.TestFixtures.money;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import ca.uregina.budgettracker.model.Budget;
import ca.uregina.budgettracker.model.Expense;
import ca.uregina.budgettracker.repository.FileBudgetRepository;
import ca.uregina.budgettracker.repository.RepositoryException;

/**
 * Integration step I2 (bottom up): the model combined with the real file repository.
 *
 * <p>Each test writes to a fresh temporary folder that JUnit deletes afterwards, so the
 * tests never touch the user's real data and never affect one another.</p>
 */
@DisplayName("Integration I2: model and file repository")
class FileRepositoryIntegrationTest {

    @TempDir
    Path folder;

    @Test
    @DisplayName("Saving and loading gives back the same categories, expenses and balances")
    void roundTrip() {
        Budget original = new Budget();
        original.addCategory("Groceries", money("400.00"));
        original.addCategory("Rent", money("900.00"));
        original.recordExpense(new Expense(new BigDecimal("62.40"), TODAY, "Groceries", "Superstore"));
        original.recordExpense(new Expense(new BigDecimal("900.00"), TODAY.minusDays(2), "Rent", "December"));

        FileBudgetRepository repository = new FileBudgetRepository(folder.resolve("data.txt"));
        repository.save(original);
        Budget loaded = repository.load();

        assertEquals(2, loaded.getCategories().size());
        assertEquals(original.getExpenses(), loaded.getExpenses());
        assertEquals(money("337.60"), loaded.getCategory("Groceries").orElseThrow().getRemaining());
        assertEquals(money("0.00"), loaded.getCategory("Rent").orElseThrow().getRemaining());
    }

    @Test
    @DisplayName("Commas, quotes, percent signs and accents in text survive a round trip")
    void specialCharacters() {
        Budget original = new Budget();
        original.addCategory("Café, \"Treats\" & more", money("50.00"));
        original.recordExpense(new Expense(new BigDecimal("4.75"), TODAY, "Café, \"Treats\" & more",
                "Latte, 100% oat milk"));

        FileBudgetRepository repository = new FileBudgetRepository(folder.resolve("data.txt"));
        repository.save(original);
        Expense loaded = repository.load().getExpenses().get(0);

        assertEquals("Café, \"Treats\" & more", loaded.getCategoryName());
        assertEquals("Latte, 100% oat milk", loaded.getDescription());
    }

    @Test
    @DisplayName("A missing data file loads as an empty budget, as on first use")
    void missingFileGivesEmptyBudget() {
        Budget loaded = new FileBudgetRepository(folder.resolve("does-not-exist.txt")).load();
        assertTrue(loaded.getCategories().isEmpty());
        assertTrue(loaded.getExpenses().isEmpty());
    }

    @Test
    @DisplayName("Saving creates missing folders and leaves no temporary file behind")
    void saveCreatesFolders() {
        Path dataFile = folder.resolve("nested").resolve("deeper").resolve("data.txt");
        new FileBudgetRepository(dataFile).save(new Budget());

        assertTrue(Files.exists(dataFile));
        assertFalse(Files.exists(dataFile.resolveSibling("data.txt.tmp")));
    }

    @Test
    @DisplayName("A damaged data file is reported with its line number instead of crashing")
    void damagedFileIsReported() throws IOException {
        Path dataFile = folder.resolve("data.txt");
        Files.write(dataFile, List.of("# header", "CATEGORY,Groceries,400.00", "EXPENSE,abc,2026-12-01,Groceries,"),
                StandardCharsets.UTF_8);

        RepositoryException error = assertThrows(RepositoryException.class,
                () -> new FileBudgetRepository(dataFile).load());
        assertTrue(error.getMessage().contains("line 3"), error.getMessage());
    }

    @Test
    @DisplayName("Unknown record types and missing fields are reported")
    void unknownRecordIsReported() throws IOException {
        Path dataFile = folder.resolve("data.txt");
        Files.write(dataFile, List.of("BUDGET,1"), StandardCharsets.UTF_8);
        assertThrows(RepositoryException.class, () -> new FileBudgetRepository(dataFile).load());

        Files.write(dataFile, List.of("CATEGORY,Groceries"), StandardCharsets.UTF_8);
        assertThrows(RepositoryException.class, () -> new FileBudgetRepository(dataFile).load());
    }

    @Test
    @DisplayName("An expense for a category that is not in the file is reported")
    void orphanExpenseIsReported() throws IOException {
        Path dataFile = folder.resolve("data.txt");
        Files.write(dataFile, List.of("EXPENSE,10.00,2026-12-01,Travel,"), StandardCharsets.UTF_8);
        assertThrows(RepositoryException.class, () -> new FileBudgetRepository(dataFile).load());
    }

    @Test
    @DisplayName("A folder that cannot be written is reported as a failed save")
    void unwritableLocationIsReported() throws IOException {
        Path blocker = folder.resolve("blocker");
        Files.writeString(blocker, "a file where a folder is expected");
        FileBudgetRepository repository = new FileBudgetRepository(blocker.resolve("data.txt"));

        assertThrows(RepositoryException.class, () -> repository.save(new Budget()));
    }
}
