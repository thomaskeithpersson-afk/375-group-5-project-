package ca.uregina.budgettracker.repository;

import ca.uregina.budgettracker.model.Budget;

/**
 * A repository that keeps the budget in memory only. Unit tests use it so that they
 * run fast, leave no files behind, and do not depend on one another.
 */
public class InMemoryBudgetRepository implements BudgetRepository {

    private Budget saved;
    private int saveCount;

    /** Creates a repository that starts with nothing saved. */
    public InMemoryBudgetRepository() {
        this(null);
    }

    /**
     * Creates a repository that starts with a budget already saved.
     *
     * @param initial the budget to return from the first load, or null for an empty budget
     */
    public InMemoryBudgetRepository(Budget initial) {
        this.saved = initial;
    }

    @Override
    public Budget load() {
        return saved == null ? new Budget() : saved;
    }

    @Override
    public void save(Budget budget) {
        this.saved = budget;
        saveCount++;
    }

    /**
     * Returns how many times the budget has been saved, so tests can check that every
     * change is saved.
     *
     * @return the number of saves
     */
    public int getSaveCount() {
        return saveCount;
    }
}
