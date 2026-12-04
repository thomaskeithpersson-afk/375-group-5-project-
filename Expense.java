package ca.uregina.budgettracker.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * One recorded expense (function F3). Expenses are immutable, so editing an expense
 * replaces it with a new object that keeps the same id.
 *
 * <p>The constructor only checks that the required values are present. Whether the
 * amount is positive and whether the category exists are business rules checked by
 * {@link Budget#recordExpense(Expense)}, so that the model refuses bad data even when
 * it is called directly (deficiency D2.5 of Design 2).</p>
 */
public final class Expense {

    /** The id given to an expense that has not been recorded in a budget yet. */
    public static final int UNSAVED_ID = 0;

    private final int id;
    private final BigDecimal amount;
    private final LocalDate date;
    private final String categoryName;
    private final String description;

    /**
     * Creates an expense that has not been recorded yet.
     *
     * @param amount       the amount spent
     * @param date         the date of the expense
     * @param categoryName the name of the category it belongs to
     * @param description  an optional description, which may be null or empty
     */
    public Expense(BigDecimal amount, LocalDate date, String categoryName, String description) {
        this(UNSAVED_ID, amount, date, categoryName, description);
    }

    private Expense(int id, BigDecimal amount, LocalDate date, String categoryName, String description) {
        if (amount == null) {
            throw new IllegalArgumentException("An amount is required.");
        }
        if (date == null) {
            throw new IllegalArgumentException("A date is required.");
        }
        if (categoryName == null) {
            throw new IllegalArgumentException("A category is required.");
        }
        this.id = id;
        this.amount = Money.of(amount);
        this.date = date;
        this.categoryName = categoryName.trim();
        this.description = description == null ? "" : description.trim();
    }

    /**
     * Returns a copy of this expense with the given id. The budget uses this when it
     * records the expense.
     *
     * @param newId the id to give the copy
     * @return a copy with the new id
     */
    Expense withId(int newId) {
        return new Expense(newId, amount, date, categoryName, description);
    }

    /** Returns the id, which is 0 until the expense is recorded. */
    public int getId() {
        return id;
    }

    /** Returns the amount spent. */
    public BigDecimal getAmount() {
        return amount;
    }

    /** Returns the date of the expense. */
    public LocalDate getDate() {
        return date;
    }

    /** Returns the name of the category. */
    public String getCategoryName() {
        return categoryName;
    }

    /** Returns the description, which may be empty. */
    public String getDescription() {
        return description;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Expense)) {
            return false;
        }
        Expense that = (Expense) other;
        return id == that.id
                && amount.equals(that.amount)
                && date.equals(that.date)
                && categoryName.equals(that.categoryName)
                && description.equals(that.description);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, amount, date, categoryName, description);
    }

    @Override
    public String toString() {
        return "#" + id + " " + date + " " + categoryName + " " + Money.format(amount)
                + (description.isEmpty() ? "" : " (" + description + ")");
    }
}
