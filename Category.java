package ca.uregina.budgettracker.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * A budget category, such as Groceries or Rent, with a spending limit.
 *
 * <p>The category keeps a running total of the money spent in it. Its status is
 * decided in one place only, {@link #getStatus()}, which fixes deficiency D2.3 of
 * Design 2 where the warning logic was split between the controller and the view.</p>
 */
public class Category {

    private final String name;
    private BigDecimal limit;
    private BigDecimal spent;

    /**
     * Creates a category with nothing spent yet.
     *
     * @param name  the category name, which must not be blank
     * @param limit the spending limit, which must be greater than zero
     */
    public Category(String name, BigDecimal limit) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("A category name is required.");
        }
        this.name = name.trim();
        this.limit = requirePositive(limit, "The limit must be greater than zero.");
        this.spent = Money.ZERO;
    }

    /**
     * Decides the status of this category from the amount spent and the limit (function F7).
     *
     * <p>This single method is the target of the boundary value tests at 80 and 100
     * percent, the decision table tests, and the state transition tests.</p>
     *
     * @return OVER_LIMIT when spending exceeds the limit, NEAR_LIMIT when spending has
     *         reached 80 percent of the limit, and UNDER_LIMIT otherwise
     */
    public BudgetStatus getStatus() {
        BigDecimal threshold = limit.multiply(BudgetStatus.NEAR_LIMIT_THRESHOLD);
        if (spent.compareTo(limit) > 0) {
            return BudgetStatus.OVER_LIMIT;
        }
        if (spent.compareTo(threshold) >= 0) {
            return BudgetStatus.NEAR_LIMIT;
        }
        return BudgetStatus.UNDER_LIMIT;
    }

    /**
     * Returns the money left before the limit is reached. The value is negative when
     * the category is over its limit.
     *
     * @return the limit minus the amount spent
     */
    public BigDecimal getRemaining() {
        return limit.subtract(spent);
    }

    /**
     * Returns how much of the limit has been used, as a whole percentage rounded down.
     *
     * @return the percentage of the limit spent
     */
    public int getPercentUsed() {
        return spent.multiply(new BigDecimal("100"))
                .divide(limit, 0, RoundingMode.DOWN)
                .intValue();
    }

    /**
     * Adds an expense amount to the total spent. Only the model package calls this,
     * through {@link Budget}, so the total always matches the recorded expenses.
     *
     * @param amount the amount to add, which must be greater than zero
     */
    void addSpending(BigDecimal amount) {
        spent = Money.of(spent.add(requirePositive(amount, "The amount must be greater than zero.")));
    }

    /**
     * Removes an expense amount from the total spent, which is used when an expense
     * is edited or deleted (function F5).
     *
     * @param amount the amount to remove, which must be greater than zero
     */
    void removeSpending(BigDecimal amount) {
        BigDecimal reduced = spent.subtract(requirePositive(amount, "The amount must be greater than zero."));
        if (reduced.signum() < 0) {
            throw new IllegalStateException("The amount spent in a category cannot become negative.");
        }
        spent = Money.of(reduced);
    }

    /**
     * Changes the spending limit (function F2).
     *
     * @param newLimit the new limit, which must be greater than zero
     */
    void setLimit(BigDecimal newLimit) {
        this.limit = requirePositive(newLimit, "The limit must be greater than zero.");
    }

    /** Returns the name. */
    public String getName() {
        return name;
    }

    /** Returns the spending limit. */
    public BigDecimal getLimit() {
        return limit;
    }

    /** Returns the amount spent so far. */
    public BigDecimal getSpent() {
        return spent;
    }

    private static BigDecimal requirePositive(BigDecimal value, String message) {
        if (value == null || value.signum() <= 0) {
            throw new IllegalArgumentException(message);
        }
        return Money.of(value);
    }

    @Override
    public String toString() {
        return name + " (" + Money.format(spent) + " of " + Money.format(limit) + ", " + getStatus().getLabel() + ")";
    }
}
