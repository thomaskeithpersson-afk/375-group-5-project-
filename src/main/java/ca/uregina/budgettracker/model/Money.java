package ca.uregina.budgettracker.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Small helper for money values.
 *
 * <p>All money in the application is a {@link BigDecimal} with exactly two decimal
 * places. This fixes deficiency D2.2 of Design 2, where the double type made totals
 * such as 80.00 come out as 79.999999 and broke the boundary value tests.</p>
 */
public final class Money {

    /** Zero dollars, with two decimal places. */
    public static final BigDecimal ZERO = new BigDecimal("0.00");

    private Money() {
        // Utility class, never instantiated.
    }

    /**
     * Converts a value to the standard money scale of two decimal places.
     *
     * @param value the value to convert, which must not be null
     * @return the same value with exactly two decimal places
     */
    public static BigDecimal of(BigDecimal value) {
        if (value == null) {
            throw new IllegalArgumentException("A money value is required.");
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Parses a money value from text such as "12.50".
     *
     * @param text the text to parse
     * @return the value with two decimal places
     */
    public static BigDecimal of(String text) {
        return of(new BigDecimal(text));
    }

    /**
     * Formats a money value for display, for example "$12.50" or "-$3.00".
     *
     * @param value the value to format
     * @return the formatted text
     */
    public static String format(BigDecimal value) {
        BigDecimal scaled = of(value);
        if (scaled.signum() < 0) {
            return "-$" + scaled.negate().toPlainString();
        }
        return "$" + scaled.toPlainString();
    }
}
