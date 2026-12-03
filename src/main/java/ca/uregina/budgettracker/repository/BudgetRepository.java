package ca.uregina.budgettracker.repository;

import ca.uregina.budgettracker.model.Budget;

/**
 * Saves and loads the budget (function F10).
 *
 * <p>Design 2 let the model write itself to a file, so every model test touched the
 * disk (deficiency D2.1). In Design 3 storage sits behind this interface. The running
 * application uses {@link FileBudgetRepository}, while unit tests use
 * {@link InMemoryBudgetRepository} and never touch the disk.</p>
 */
public interface BudgetRepository {

    /**
     * Loads the saved budget. If nothing has been saved yet, an empty budget is returned.
     *
     * @return the saved budget, or an empty budget
     * @throws RepositoryException if the saved data cannot be read
     */
    Budget load();

    /**
     * Saves the budget, replacing anything saved before.
     *
     * @param budget the budget to save
     * @throws RepositoryException if the data cannot be written
     */
    void save(Budget budget);
}
