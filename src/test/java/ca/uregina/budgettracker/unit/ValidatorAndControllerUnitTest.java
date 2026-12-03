package ca.uregina.budgettracker.unit;

import static ca.uregina.budgettracker.support.TestFixtures.FIXED_CLOCK;
import static ca.uregina.budgettracker.support.TestFixtures.TODAY;
import static ca.uregina.budgettracker.support.TestFixtures.newController;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import ca.uregina.budgettracker.controller.BudgetController;
import ca.uregina.budgettracker.controller.OperationResult;
import ca.uregina.budgettracker.repository.FileBudgetRepository;
import ca.uregina.budgettracker.repository.InMemoryBudgetRepository;
import ca.uregina.budgettracker.validation.InputValidator;
import ca.uregina.budgettracker.validation.ValidationResult;

/**
 * Unit tests for the validator, the result classes and the controller's guard clauses.
 */
@DisplayName("Unit tests of the validator and controller")
class ValidatorAndControllerUnitTest {

    @Test
    @DisplayName("The validator uses the clock it was given to decide today's date")
    void validatorUsesClock() {
        InputValidator validator = new InputValidator(FIXED_CLOCK);
        assertEquals(TODAY, validator.today());
        assertThrows(IllegalArgumentException.class, () -> new InputValidator(null));
    }

    @Test
    @DisplayName("Spaces around typed values are ignored")
    void inputIsTrimmed() {
        InputValidator validator = new InputValidator(FIXED_CLOCK);
        assertEquals("12.00", validator.validateAmount("  12 ").getValue().toPlainString());
        assertEquals("Rent", validator.validateCategoryName("  Rent ").getValue());
        assertEquals(TODAY, validator.validateDate(" 2026-12-03 ").getValue());
        assertEquals("note", validator.validateDescription(" note ").getValue());
    }

    @Test
    @DisplayName("Filter dates may be empty, but not badly formatted")
    void filterDates() {
        InputValidator validator = new InputValidator(FIXED_CLOCK);
        assertNull(validator.validateFilterDate("").getValue());
        assertNull(validator.validateFilterDate(null).getValue());
        assertEquals(TODAY, validator.validateFilterDate("2026-12-03").getValue());
        assertFalse(validator.validateFilterDate("Dec 3").isValid());
    }

    @Test
    @DisplayName("An invalid validation result has a message and no value")
    void validationResult() {
        ValidationResult<String> invalid = ValidationResult.invalid("Bad input.");
        ValidationResult<String> valid = ValidationResult.valid("ok");
        assertEquals("Bad input.", invalid.getErrorMessage());
        assertThrows(IllegalStateException.class, invalid::getValue);
        assertNull(valid.getErrorMessage());
        assertEquals("valid(ok)", valid.toString());
        assertEquals("invalid(Bad input.)", invalid.toString());
    }

    @Test
    @DisplayName("The controller needs a repository and reports today's date for the form")
    void controllerBasics() {
        assertThrows(IllegalArgumentException.class, () -> new BudgetController(null, FIXED_CLOCK));
        BudgetController controller = newController();
        assertEquals("2026-12-03", controller.todayText());
        assertTrue(controller.getCategoryNames().isEmpty());
    }

    @Test
    @DisplayName("Every check in the controller's edit operation rejects bad input")
    void editExpenseGuards() {
        BudgetController controller = newController();
        controller.createCategory("Rent", "900");
        controller.recordExpense("100", "2026-12-01", "Rent", "");

        assertFalse(controller.editExpense(1, "x", "2026-12-01", "Rent", "").isSuccessful());
        assertFalse(controller.editExpense(1, "1", "2099-01-01", "Rent", "").isSuccessful());
        assertFalse(controller.editExpense(1, "1", "2026-12-01", "", "").isSuccessful());
        assertFalse(controller.editExpense(1, "1", "2026-12-01", "Travel", "").isSuccessful());
        assertFalse(controller.editExpense(1, "1", "2026-12-01", "Rent", "d".repeat(101)).isSuccessful());
        assertEquals("100.00", controller.getSummaries().get(0).spent().toPlainString());
    }

    @Test
    @DisplayName("Creating a category rejects a bad name, and recording rejects a long description")
    void createAndRecordGuards() {
        BudgetController controller = newController();
        assertFalse(controller.createCategory("", "100").isSuccessful());
        controller.createCategory("Rent", "900");
        assertFalse(controller.recordExpense("1", "2026-12-01", "Rent", "d".repeat(101)).isSuccessful());
        assertEquals(OperationResult.Kind.SUCCESS, controller.deleteCategory("Rent").getKind());
        assertEquals("Category Rent deleted.", newDeletedMessage());
    }

    private String newDeletedMessage() {
        BudgetController controller = newController();
        controller.createCategory("Rent", "900");
        return controller.deleteCategory("Rent").getMessage();
    }

    @Test
    @DisplayName("Deleting a category with one expense uses the singular word")
    void deleteMessageSingular() {
        BudgetController controller = newController();
        controller.createCategory("Rent", "900");
        controller.recordExpense("100", "2026-12-01", "Rent", "");
        assertEquals("Category Rent deleted along with 1 expense.", controller.deleteCategory("Rent").getMessage());
    }

    @Test
    @DisplayName("Results describe themselves, and the repositories check their arguments")
    void resultsAndRepositories() {
        BudgetController controller = newController();
        OperationResult result = controller.createCategory("Rent", "900");
        assertTrue(result.toString().startsWith("SUCCESS"));
        assertEquals(1, controller.getSummaries().size());
        assertTrue(controller.listExpenses("", "", "").isValid());
        assertFalse(controller.listExpenses(null, "", "bad").isValid());

        assertThrows(IllegalArgumentException.class, () -> new FileBudgetRepository(null));
        FileBudgetRepository file = new FileBudgetRepository(Path.of("unused.txt"));
        assertEquals(Path.of("unused.txt"), file.getFile());
        assertThrows(IllegalArgumentException.class, () -> file.save(null));
        assertEquals(0, new InMemoryBudgetRepository().getSaveCount());
    }
}
