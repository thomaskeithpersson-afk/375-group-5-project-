package ca.uregina.budgettracker.validation;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

import ca.uregina.budgettracker.model.Money;

/**
 * Checks every piece of text the user types before it reaches the model (function F8).
 *
 * <p>In Design 2 this checking lived inside the view, so it could only be tested
 * through the window (deficiency D2.5). Here it is a plain class that the equivalence
 * class and boundary value tests call directly. The clock is passed in, so tests can
 * fix "today" to any date they choose (deficiency D2.6).</p>
 */
public class InputValidator {

    /** The largest amount or limit the application accepts. */
    public static final BigDecimal MAX_AMOUNT = new BigDecimal("1000000.00");

    /** The longest category name the application accepts. */
    public static final int MAX_CATEGORY_NAME_LENGTH = 30;

    /** The longest expense description the application accepts. */
    public static final int MAX_DESCRIPTION_LENGTH = 100;

    /** Dates must be typed as year, month and day, for example 2026-12-03. */
    public static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);

    private final Clock clock;

    /**
     * Creates a validator.
     *
     * @param clock the clock used to decide what today's date is
     */
    public InputValidator(Clock clock) {
        if (clock == null) {
            throw new IllegalArgumentException("A clock is required.");
        }
        this.clock = clock;
    }

    /**
     * Checks an expense amount typed by the user.
     *
     * <p>Valid amounts are numbers greater than zero, with at most two decimal places,
     * and no larger than {@link #MAX_AMOUNT}.</p>
     *
     * @param text the text typed by the user
     * @return the amount with two decimal places, or an error message
     */
    public ValidationResult<BigDecimal> validateAmount(String text) {
        return validateMoney(text, "amount");
    }

    /**
     * Checks a category spending limit typed by the user. The rules are the same as
     * for an amount.
     *
     * @param text the text typed by the user
     * @return the limit with two decimal places, or an error message
     */
    public ValidationResult<BigDecimal> validateLimit(String text) {
        return validateMoney(text, "limit");
    }

    /**
     * Checks an expense date typed by the user. The date must use the format
     * year, month, day (for example 2026-12-03), must exist on the calendar, and must
     * not be in the future.
     *
     * @param text the text typed by the user
     * @return the date, or an error message
     */
    public ValidationResult<LocalDate> validateDate(String text) {
        if (text == null || text.isBlank()) {
            return ValidationResult.invalid("Please enter a date.");
        }
        LocalDate date;
        try {
            date = LocalDate.parse(text.trim(), DATE_FORMAT);
        } catch (DateTimeParseException e) {
            return ValidationResult.invalid("Please enter a real date in the format YYYY-MM-DD.");
        }
        if (date.isAfter(today())) {
            return ValidationResult.invalid("The date cannot be in the future.");
        }
        return ValidationResult.valid(date);
    }

    /**
     * Checks an optional date used to filter the expense list. An empty value is
     * valid and means "no filter".
     *
     * @param text the text typed by the user
     * @return the date, null for no filter, or an error message
     */
    public ValidationResult<LocalDate> validateFilterDate(String text) {
        if (text == null || text.isBlank()) {
            return ValidationResult.valid(null);
        }
        try {
            return ValidationResult.valid(LocalDate.parse(text.trim(), DATE_FORMAT));
        } catch (DateTimeParseException e) {
            return ValidationResult.invalid("Please enter filter dates in the format YYYY-MM-DD.");
        }
    }

    /**
     * Checks a category name. It must not be blank and must be at most
     * {@link #MAX_CATEGORY_NAME_LENGTH} characters long once spaces at either end are removed.
     *
     * @param text the text typed by the user
     * @return the trimmed name, or an error message
     */
    public ValidationResult<String> validateCategoryName(String text) {
        if (text == null || text.isBlank()) {
            return ValidationResult.invalid("Please choose or enter a category.");
        }
        String name = text.trim();
        if (name.length() > MAX_CATEGORY_NAME_LENGTH) {
            return ValidationResult.invalid(
                    "The category name cannot be longer than " + MAX_CATEGORY_NAME_LENGTH + " characters.");
        }
        return ValidationResult.valid(name);
    }

    /**
     * Checks an optional description. It may be empty, but it cannot be longer than
     * {@link #MAX_DESCRIPTION_LENGTH} characters.
     *
     * @param text the text typed by the user
     * @return the trimmed description, or an error message
     */
    public ValidationResult<String> validateDescription(String text) {
        String description = text == null ? "" : text.trim();
        if (description.length() > MAX_DESCRIPTION_LENGTH) {
            return ValidationResult.invalid(
                    "The description cannot be longer than " + MAX_DESCRIPTION_LENGTH + " characters.");
        }
        return ValidationResult.valid(description);
    }

    /**
     * Returns today's date according to the clock given to this validator.
     *
     * @return today's date
     */
    public LocalDate today() {
        return LocalDate.now(clock);
    }

    private ValidationResult<BigDecimal> validateMoney(String text, String fieldName) {
        if (text == null || text.isBlank()) {
            return ValidationResult.invalid("Please enter an " + fieldName + ".");
        }
        BigDecimal value;
        try {
            value = new BigDecimal(text.trim());
        } catch (NumberFormatException e) {
            return ValidationResult.invalid("The " + fieldName + " must be a number.");
        }
        if (value.signum() <= 0) {
            return ValidationResult.invalid("The " + fieldName + " must be greater than zero.");
        }
        if (value.stripTrailingZeros().scale() > 2) {
            return ValidationResult.invalid("The " + fieldName + " can have at most two decimal places.");
        }
        if (value.compareTo(MAX_AMOUNT) > 0) {
            return ValidationResult.invalid("The " + fieldName + " cannot be more than " + Money.format(MAX_AMOUNT) + ".");
        }
        return ValidationResult.valid(Money.of(value));
    }
}
