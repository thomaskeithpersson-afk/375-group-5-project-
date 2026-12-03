package ca.uregina.budgettracker.equivalence;

import static ca.uregina.budgettracker.support.TestFixtures.FIXED_CLOCK;
import static ca.uregina.budgettracker.support.TestFixtures.money;
import static ca.uregina.budgettracker.support.TestFixtures.newController;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import ca.uregina.budgettracker.controller.BudgetController;
import ca.uregina.budgettracker.controller.OperationResult;
import ca.uregina.budgettracker.validation.InputValidator;
import ca.uregina.budgettracker.validation.ValidationResult;

/**
 * Equivalence class testing of the inputs to "record an expense".
 *
 * <p>Each input is divided into one valid class and several invalid classes (see
 * TESTING.md, section 4). The tests follow the strong robust approach for single
 * inputs: one representative value from every class is tested while the other inputs
 * stay valid. The last group of tests sends each invalid class through the controller
 * and checks that the stored balance does not change, which is the metric for
 * objective O3.</p>
 */
@DisplayName("Equivalence class testing")
class EquivalenceClassTest {

    private InputValidator validator;
    private BudgetController controller;

    @BeforeEach
    void setUp() {
        validator = new InputValidator(FIXED_CLOCK);
        controller = newController();
        controller.createCategory("Groceries", "400.00");
    }

    // --------------------------------------------------------------- amount

    @Test
    @DisplayName("A1 valid: a positive number with up to two decimals")
    void amountValidClass() {
        ValidationResult<?> result = validator.validateAmount("25.50");
        assertTrue(result.isValid());
        assertEquals(money("25.50"), result.getValue());
    }

    @ParameterizedTest(name = "{0}: \"{1}\" is rejected")
    @CsvSource({
        "A2 empty,             ''",
        "A3 only spaces,       '   '",
        "A4 not a number,      abc",
        "A5 zero,              0",
        "A6 negative,          -5.00",
        "A7 too many decimals, 10.555",
        "A8 above maximum,     2000000"
    })
    @DisplayName("A2 to A8 invalid amount classes")
    void amountInvalidClasses(String equivalenceClass, String amount) {
        assertFalse(validator.validateAmount(amount).isValid(), equivalenceClass);
    }

    @Test
    @DisplayName("A2 null amount is treated like an empty field")
    void amountNull() {
        assertFalse(validator.validateAmount(null).isValid());
    }

    // ----------------------------------------------------------------- date

    @Test
    @DisplayName("D1 valid: a real date in the format YYYY-MM-DD, not in the future")
    void dateValidClass() {
        assertTrue(validator.validateDate("2026-11-15").isValid());
    }

    @ParameterizedTest(name = "{0}: \"{1}\" is rejected")
    @CsvSource({
        "D2 empty,          ''",
        "D3 wrong format,   15/11/2026",
        "D3 wrong format,   2026-1-5",
        "D4 impossible day, 2026-02-30",
        "D4 impossible day, 2026-13-01",
        "D5 future date,    2027-01-01"
    })
    @DisplayName("D2 to D5 invalid date classes")
    void dateInvalidClasses(String equivalenceClass, String date) {
        assertFalse(validator.validateDate(date).isValid(), equivalenceClass);
    }

    // ------------------------------------------------------------- category

    @Test
    @DisplayName("C1 valid: the name of a category that exists")
    void categoryValidClass() {
        OperationResult result = controller.recordExpense("10.00", "2026-12-01", "Groceries", "");
        assertTrue(result.isSuccessful());
    }

    @Test
    @DisplayName("C1 valid: category names are matched without regard to case")
    void categoryValidClassDifferentCase() {
        OperationResult result = controller.recordExpense("10.00", "2026-12-01", "GROCERIES", "");
        assertTrue(result.isSuccessful());
    }

    @ParameterizedTest(name = "{0}: \"{1}\" is rejected")
    @CsvSource({
        "C2 blank,           ''",
        "C3 does not exist,  Travel",
        "C4 too long,        ThisCategoryNameIsMuchTooLongToUse"
    })
    @DisplayName("C2 to C4 invalid category classes")
    void categoryInvalidClasses(String equivalenceClass, String category) {
        OperationResult result = controller.recordExpense("10.00", "2026-12-01", category, "");
        assertFalse(result.isSuccessful(), equivalenceClass);
    }

    // ---------------------------------------------------------- description

    @Test
    @DisplayName("E1 valid: an empty description is allowed")
    void descriptionEmptyIsValid() {
        assertTrue(validator.validateDescription("").isValid());
        assertTrue(validator.validateDescription(null).isValid());
    }

    @Test
    @DisplayName("E2 invalid: a description over 100 characters")
    void descriptionTooLong() {
        assertFalse(validator.validateDescription("x".repeat(150)).isValid());
    }

    // ------------------------------------------- objective O3, data unchanged

    @ParameterizedTest(name = "{0} leaves the balance unchanged")
    @CsvSource({
        "A2 empty amount,      '',      2026-12-01, Groceries",
        "A4 not a number,      abc,     2026-12-01, Groceries",
        "A5 zero amount,       0,       2026-12-01, Groceries",
        "A6 negative amount,   -5,      2026-12-01, Groceries",
        "A7 too many decimals, 1.999,   2026-12-01, Groceries",
        "A8 above maximum,     5000000, 2026-12-01, Groceries",
        "D2 empty date,        10.00,   '',         Groceries",
        "D3 wrong format,      10.00,   01-12-2026, Groceries",
        "D4 impossible day,    10.00,   2026-02-30, Groceries",
        "D5 future date,       10.00,   2030-01-01, Groceries",
        "C2 blank category,    10.00,   2026-12-01, ''",
        "C3 unknown category,  10.00,   2026-12-01, Travel"
    })
    @DisplayName("O3: no invalid class changes a stored balance")
    void invalidInputLeavesBalanceUnchanged(String equivalenceClass, String amount, String date, String category) {
        OperationResult result = controller.recordExpense(amount, date, category, "");

        assertEquals(OperationResult.Kind.ERROR, result.getKind(), equivalenceClass);
        assertEquals(money("0.00"), controller.getSummaries().get(0).spent(), equivalenceClass);
        assertTrue(controller.listExpenses(null, "", "").expenses().isEmpty(), equivalenceClass);
    }
}
