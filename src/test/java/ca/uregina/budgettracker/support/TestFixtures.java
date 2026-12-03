package ca.uregina.budgettracker.support;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import ca.uregina.budgettracker.controller.BudgetController;
import ca.uregina.budgettracker.model.Budget;
import ca.uregina.budgettracker.model.Category;
import ca.uregina.budgettracker.model.Expense;
import ca.uregina.budgettracker.repository.BudgetRepository;
import ca.uregina.budgettracker.repository.InMemoryBudgetRepository;
import ca.uregina.budgettracker.repository.RepositoryException;

/**
 * Shared helpers for the test suite.
 *
 * <p>Every test uses the same fixed clock, so "today" is always 2026-12-03 no matter
 * when the tests are run (deficiency D2.6 of Design 2).</p>
 */
public final class TestFixtures {

    /** The date every test treats as today. */
    public static final LocalDate TODAY = LocalDate.of(2026, 12, 3);

    /** A clock frozen at noon on {@link #TODAY}. */
    public static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-12-03T12:00:00Z"), ZoneOffset.UTC);

    private TestFixtures() {
    }

    /** Shorthand for a money value, for example money("80.00"). */
    public static BigDecimal money(String value) {
        return new BigDecimal(value).setScale(2);
    }

    /** Creates a controller backed by an empty in memory repository. */
    public static BudgetController newController() {
        return new BudgetController(new InMemoryBudgetRepository(), FIXED_CLOCK);
    }

    /** Creates a budget with one category. */
    public static Budget budgetWithCategory(String name, String limit) {
        Budget budget = new Budget();
        budget.addCategory(name, money(limit));
        return budget;
    }

    /** Creates an expense dated {@link #TODAY}. */
    public static Expense expense(String amount, String category) {
        return new Expense(new BigDecimal(amount), TODAY, category, "");
    }

    /** Records expenses in a category until the given total has been spent. */
    public static Category spend(Budget budget, String category, String total) {
        budget.recordExpense(expense(total, category));
        return budget.getCategory(category).orElseThrow();
    }

    /**
     * A repository that always fails, used to check that the controller reports a
     * failed save instead of crashing (deficiency D2.1 of Design 2).
     */
    public static final class FailingRepository implements BudgetRepository {
        @Override
        public Budget load() {
            return new Budget();
        }

        @Override
        public void save(Budget budget) {
            throw new RepositoryException("The disk is full.");
        }
    }
}
