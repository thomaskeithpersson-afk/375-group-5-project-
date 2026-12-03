package ca.uregina.budgettracker.boundary;

import static ca.uregina.budgettracker.support.TestFixtures.FIXED_CLOCK;
import static ca.uregina.budgettracker.support.TestFixtures.budgetWithCategory;
import static ca.uregina.budgettracker.support.TestFixtures.spend;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import ca.uregina.budgettracker.model.Budget;
import ca.uregina.budgettracker.model.BudgetStatus;
import ca.uregina.budgettracker.validation.InputValidator;

/**
 * Boundary value testing (robust boundary value analysis).
 *
 * <p>For every boundary the tests use the value just below it, the value on it, and
 * the value just above it. Money values move in steps of one cent, text lengths in
 * steps of one character, and dates in steps of one day. TESTING.md, section 5,
 * lists every boundary and the reason it exists.</p>
 */
@DisplayName("Boundary value testing")
class BoundaryValueTest {

    private InputValidator validator;

    @BeforeEach
    void setUp() {
        validator = new InputValidator(FIXED_CLOCK);
    }

    /**
     * B1 and B2: the status boundaries of a category with a limit of $100.00.
     * The near limit boundary is at 80 percent ($80.00), and the over limit boundary is
     * just above 100 percent (more than $100.00).
     */
    @ParameterizedTest(name = "spent {0} of 100.00 gives {1}")
    @CsvSource({
        "0.01,   UNDER_LIMIT",
        "50.00,  UNDER_LIMIT",
        "79.99,  UNDER_LIMIT",
        "80.00,  NEAR_LIMIT",
        "80.01,  NEAR_LIMIT",
        "99.99,  NEAR_LIMIT",
        "100.00, NEAR_LIMIT",
        "100.01, OVER_LIMIT",
        "150.00, OVER_LIMIT"
    })
    @DisplayName("B1, B2: category status around 80 percent and 100 percent of the limit")
    void statusBoundaries(String spent, BudgetStatus expected) {
        Budget budget = budgetWithCategory("Groceries", "100.00");
        assertEquals(expected, spend(budget, "Groceries", spent).getStatus());
    }

    /** B1 again with a limit that does not divide evenly: 80 percent of 33.33 is 26.664. */
    @ParameterizedTest(name = "spent {0} of 33.33 gives {1}")
    @CsvSource({
        "26.66, UNDER_LIMIT",
        "26.67, NEAR_LIMIT",
        "33.33, NEAR_LIMIT",
        "33.34, OVER_LIMIT"
    })
    @DisplayName("B1, B2: status boundaries with an uneven limit")
    void statusBoundariesUnevenLimit(String spent, BudgetStatus expected) {
        Budget budget = budgetWithCategory("Coffee", "33.33");
        assertEquals(expected, spend(budget, "Coffee", spent).getStatus());
    }

    /** B3 and B4: the smallest and largest amounts that are accepted. */
    @ParameterizedTest(name = "amount {0} is valid: {1}")
    @CsvSource({
        "0.00,       false",
        "0.01,       true",
        "0.02,       true",
        "999999.99,  true",
        "1000000.00, true",
        "1000000.01, false"
    })
    @DisplayName("B3, B4: amount range from $0.01 to $1,000,000.00")
    void amountRange(String amount, boolean valid) {
        assertEquals(valid, validator.validateAmount(amount).isValid());
    }

    /** B5: the number of decimal places, where two is accepted and three is not. */
    @ParameterizedTest(name = "amount {0} is valid: {1}")
    @CsvSource({
        "12.3,   true",
        "12.34,  true",
        "12.345, false",
        "12.340, true"
    })
    @DisplayName("B5: at most two decimal places")
    void decimalPlaces(String amount, boolean valid) {
        assertEquals(valid, validator.validateAmount(amount).isValid());
    }

    /** B3 and B4 applied to the category limit, which follows the same rules as an amount. */
    @ParameterizedTest(name = "limit {0} is valid: {1}")
    @CsvSource({
        "0.00,       false",
        "0.01,       true",
        "1000000.00, true",
        "1000000.01, false"
    })
    @DisplayName("B3, B4: limit range")
    void limitRange(String limit, boolean valid) {
        assertEquals(valid, validator.validateLimit(limit).isValid());
    }

    /** B6: category name length, from 1 to 30 characters. */
    @ParameterizedTest(name = "a name of {0} characters is valid: {1}")
    @CsvSource({
        "0,  false",
        "1,  true",
        "2,  true",
        "29, true",
        "30, true",
        "31, false"
    })
    @DisplayName("B6: category name length")
    void categoryNameLength(int length, boolean valid) {
        assertEquals(valid, validator.validateCategoryName("x".repeat(length)).isValid());
    }

    /** B7: description length, from 0 to 100 characters. */
    @ParameterizedTest(name = "a description of {0} characters is valid: {1}")
    @CsvSource({
        "0,   true",
        "99,  true",
        "100, true",
        "101, false"
    })
    @DisplayName("B7: description length")
    void descriptionLength(int length, boolean valid) {
        assertEquals(valid, validator.validateDescription("d".repeat(length)).isValid());
    }

    /** B8: the latest accepted date is today, 2026-12-03 on the fixed test clock. */
    @ParameterizedTest(name = "date {0} is valid: {1}")
    @CsvSource({
        "2026-12-02, true",
        "2026-12-03, true",
        "2026-12-04, false"
    })
    @DisplayName("B8: expense date up to and including today")
    void latestDate(String date, boolean valid) {
        assertEquals(valid, validator.validateDate(date).isValid());
    }

    /** B9: calendar boundaries, such as the last day of February in a normal year. */
    @ParameterizedTest(name = "date {0} is valid: {1}")
    @CsvSource({
        "2026-02-28, true",
        "2026-02-29, false",
        "2024-02-29, true",
        "2026-11-30, true",
        "2026-11-31, false"
    })
    @DisplayName("B9: last day of the month")
    void endOfMonth(String date, boolean valid) {
        assertEquals(valid, validator.validateDate(date).isValid());
    }
}
