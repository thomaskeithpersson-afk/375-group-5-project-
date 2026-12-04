package ca.uregina.budgettracker.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * The whole budget: every category and every recorded expense.
 *
 * <p>This class holds the business rules of the application. It never reads or writes
 * files and never reads the system clock, so it can be unit tested completely without
 * touching the disk (deficiencies D2.1 and D2.6 of Design 2).</p>
 */
public class Budget {

    /** Categories ordered by name, with lookups that ignore upper and lower case. */
    private final Map<String, Category> categories = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private final List<Expense> expenses = new ArrayList<>();
    private int nextExpenseId = 1;

    // ------------------------------------------------------------------ categories

    /**
     * Creates a new budget category (function F1).
     *
     * @param name  the category name
     * @param limit the spending limit, which must be greater than zero
     * @return the new category
     * @throws IllegalArgumentException if a category with the same name already exists
     */
    public Category addCategory(String name, BigDecimal limit) {
        Category category = new Category(name, limit);
        if (categories.containsKey(category.getName())) {
            throw new IllegalArgumentException("A category named " + category.getName() + " already exists.");
        }
        categories.put(category.getName(), category);
        return category;
    }

    /**
     * Changes the limit of an existing category (function F2).
     *
     * @param name     the category to change
     * @param newLimit the new limit, which must be greater than zero
     * @return the status of the category after the change
     */
    public BudgetStatus changeLimit(String name, BigDecimal newLimit) {
        Category category = requireCategory(name);
        category.setLimit(newLimit);
        return category.getStatus();
    }

    /**
     * Deletes a category together with all of its expenses (function F2).
     *
     * @param name the category to delete
     * @return the number of expenses that were deleted with it
     */
    public int deleteCategory(String name) {
        Category category = requireCategory(name);
        int before = expenses.size();
        expenses.removeIf(e -> e.getCategoryName().equalsIgnoreCase(category.getName()));
        categories.remove(category.getName());
        return before - expenses.size();
    }

    /** Returns the category with this name, ignoring case, if it exists. */
    public Optional<Category> getCategory(String name) {
        if (name == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(categories.get(name.trim()));
    }

    /** Returns every category, ordered by name. */
    public Collection<Category> getCategories() {
        return Collections.unmodifiableCollection(categories.values());
    }

    // ------------------------------------------------------------------- expenses

    /**
     * Records an expense and subtracts it from the remaining funds of its category
     * (functions F3 and F5).
     *
     * <p>This method is the unit chosen for path testing and data flow testing. The
     * node numbers in the comments match the control flow graph in TESTING.md.</p>
     *
     * @param expense the expense to record
     * @return the status of the category after the expense is added
     * @throws IllegalArgumentException if the expense is missing, its category does
     *                                  not exist, or its amount is not greater than zero
     */
    public BudgetStatus recordExpense(Expense expense) {
        if (expense == null) {                                                  // node 1
            throw new IllegalArgumentException("An expense is required.");     // node 2
        }
        Category category = categories.get(expense.getCategoryName());        // node 3
        if (category == null) {                                                 // node 3
            throw new IllegalArgumentException(                                 // node 4
                    "The category " + expense.getCategoryName() + " does not exist.");
        }
        BigDecimal amount = expense.getAmount();                                // node 5
        if (amount.signum() <= 0) {                                             // node 5
            throw new IllegalArgumentException("The amount must be greater than zero."); // node 6
        }
        category.addSpending(amount);                                           // node 7
        expenses.add(expense.withId(nextExpenseId++));                          // node 7
        return category.getStatus();                                            // node 8
    }

    /**
     * Replaces an existing expense with new values and moves its amount between
     * categories if needed (functions F4 and F5).
     *
     * @param id      the id of the expense to edit
     * @param updated the new values for the expense
     * @return the status of the category the expense now belongs to
     */
    public BudgetStatus editExpense(int id, Expense updated) {
        if (updated == null) {
            throw new IllegalArgumentException("An expense is required.");
        }
        int index = indexOf(id);
        Expense original = expenses.get(index);
        Category newCategory = requireCategory(updated.getCategoryName());
        if (updated.getAmount().signum() <= 0) {
            throw new IllegalArgumentException("The amount must be greater than zero.");
        }
        Category oldCategory = requireCategory(original.getCategoryName());
        oldCategory.removeSpending(original.getAmount());
        newCategory.addSpending(updated.getAmount());
        expenses.set(index, updated.withId(id));
        return newCategory.getStatus();
    }

    /**
     * Deletes an expense and gives its amount back to its category (functions F4 and F5).
     *
     * @param id the id of the expense to delete
     * @return the status of the category after the expense is removed
     */
    public BudgetStatus deleteExpense(int id) {
        int index = indexOf(id);
        Expense removed = expenses.remove(index);
        Category category = requireCategory(removed.getCategoryName());
        category.removeSpending(removed.getAmount());
        return category.getStatus();
    }

    /** Returns the expense with this id, if it exists. */
    public Optional<Expense> getExpense(int id) {
        return expenses.stream().filter(e -> e.getId() == id).findFirst();
    }

    /**
     * Returns every recorded expense, oldest first.
     *
     * @return a read only list of expenses
     */
    public List<Expense> getExpenses() {
        return Collections.unmodifiableList(expenses);
    }

    /**
     * Lists the expenses that match a filter (function F9). Any filter value may be
     * null, which means that filter is not applied.
     *
     * @param categoryName only include this category, or null for all categories
     * @param from         only include expenses on or after this date, or null
     * @param to           only include expenses on or before this date, or null
     * @return the matching expenses, oldest date first
     */
    public List<Expense> findExpenses(String categoryName, LocalDate from, LocalDate to) {
        List<Expense> result = new ArrayList<>();
        for (Expense expense : expenses) {
            boolean categoryMatches = categoryName == null
                    || expense.getCategoryName().equalsIgnoreCase(categoryName.trim());
            boolean afterStart = from == null || !expense.getDate().isBefore(from);
            boolean beforeEnd = to == null || !expense.getDate().isAfter(to);
            if (categoryMatches && afterStart && beforeEnd) {
                result.add(expense);
            }
        }
        result.sort((a, b) -> a.getDate().compareTo(b.getDate()));
        return result;
    }

    // -------------------------------------------------------------------- helpers

    private Category requireCategory(String name) {
        return getCategory(name).orElseThrow(
                () -> new IllegalArgumentException("The category " + name + " does not exist."));
    }

    private int indexOf(int id) {
        for (int i = 0; i < expenses.size(); i++) {
            if (expenses.get(i).getId() == id) {
                return i;
            }
        }
        throw new IllegalArgumentException("No expense with id " + id + " exists.");
    }
}
