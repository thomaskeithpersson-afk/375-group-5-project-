package ca.uregina.budgettracker.validation;

/**
 * The outcome of checking one piece of user input. A valid result carries the parsed
 * value, and an invalid result carries a message that explains the problem to the user.
 *
 * @param <T> the type of the parsed value
 */
public final class ValidationResult<T> {

    private final T value;
    private final String errorMessage;

    private ValidationResult(T value, String errorMessage) {
        this.value = value;
        this.errorMessage = errorMessage;
    }

    /**
     * Creates a successful result.
     *
     * @param value the parsed value
     * @param <T>   the type of the value
     * @return a valid result holding the value
     */
    public static <T> ValidationResult<T> valid(T value) {
        return new ValidationResult<>(value, null);
    }

    /**
     * Creates a failed result.
     *
     * @param message the reason the input was rejected
     * @param <T>     the type the value would have had
     * @return an invalid result holding the message
     */
    public static <T> ValidationResult<T> invalid(String message) {
        return new ValidationResult<>(null, message);
    }

    /** Returns true when the input was accepted. */
    public boolean isValid() {
        return errorMessage == null;
    }

    /**
     * Returns the parsed value.
     *
     * @return the value
     * @throws IllegalStateException if the result is invalid
     */
    public T getValue() {
        if (!isValid()) {
            throw new IllegalStateException("An invalid result has no value: " + errorMessage);
        }
        return value;
    }

    /**
     * Returns the error message, or null when the result is valid.
     *
     * @return the error message
     */
    public String getErrorMessage() {
        return errorMessage;
    }

    @Override
    public String toString() {
        return isValid() ? "valid(" + value + ")" : "invalid(" + errorMessage + ")";
    }
}
