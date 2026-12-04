package ca.uregina.budgettracker.model;

import java.math.BigDecimal;

/**
 * The three states a budget category can be in.
 *
 * <p>Design 3 replaces the separate "near limit" and "over limit" flags of Design 2
 * with this enumeration, so an impossible combination such as "over limit but not
 * near limit" can no longer exist. These three values are also the states used for
 * state transition testing.</p>
 */
public enum BudgetStatus {

    /** Spending is below 80 percent of the limit. */
    UNDER_LIMIT("Under limit"),

    /** Spending is at least 80 percent of the limit but has not exceeded it. */
    NEAR_LIMIT("Near limit"),

    /** Spending is greater than the limit. */
    OVER_LIMIT("Over limit");

    /** The fraction of the limit at which the user is first warned (function F7). */
    public static final BigDecimal NEAR_LIMIT_THRESHOLD = new BigDecimal("0.80");

    private final String label;

    BudgetStatus(String label) {
        this.label = label;
    }

    /**
     * Returns a readable name for the status, used by the view.
     *
     * @return the label shown to the user
     */
    public String getLabel() {
        return label;
    }
}
