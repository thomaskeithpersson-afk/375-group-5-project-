package ca.uregina.budgettracker.controller;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import ca.uregina.budgettracker.model.Budget;
import ca.uregina.budgettracker.model.BudgetStatus;
import ca.uregina.budgettracker.model.Category;
import ca.uregina.budgettracker.model.Expense;
import ca.uregina.budgettracker.model.Money;
import ca.uregina.budgettracker.repository.BudgetRepository;
import ca.uregina.budgettracker.repository.RepositoryException;
import ca.uregina.budgettracker.validation.InputValidator;
import ca.uregina.budgettracker.validation.ValidationResult;

/**
 * The controller of the Model View Controller architecture.
 *
 * <p>The view passes the raw text typed by the user to this class. The controller checks
 * it with the {@link InputValidator}, asks the {@link Budget} model to make the change,
 * saves the result through the {@link BudgetRepository}, and returns an
 * {@link OperationResult} with a message for the user. Every use case can therefore be
 * tested through this class without opening a window.</p>
 */
public class BudgetController {

    private final BudgetRepository repository;
    private final InputValidator validator;
    private final Budget budget;

    /**
     * Creates a controller and loads the saved budget (function F10).
     *
     * @param repository where the budget is saved and loaded
     * @param clock      the clock used to decide today's date
     * @throws RepositoryException if the saved data cannot be read
     */
    public BudgetController(BudgetRepository repository, Clock clock) {
        if (repository == null) {
            throw new IllegalArgumentException("A repository is required.");
        }
        this.repository = repository;
        this.validator = new InputValidator(clock);
        this.budget = repository.load();
    }

    // ------------------------------------------------------------------ categories

    /**
     * Creates a new budget category (use case UC1, function F1).
     *
     * @param nameText  the category name typed by the user
     * @param limitText the spending limit typed by the user
     * @return the outcome, with a message for the user
     */
    public OperationResult createCategory(String nameText, String limitText) {
        ValidationResult<String> name = validator.validateCategoryName(nameText);
        if (!name.isValid()) {
            return OperationResult.error(name.getErrorMessage());
        }
        ValidationResult<BigDecimal> limit = validator.validateLimit(limitText);
        if (!limit.isValid()) {
            return OperationResult.error(limit.getErrorMessage());
        }
        if (budget.getCategory(name.getValue()).isPresent()) {
            return OperationResult.error("A category named " + name.getValue() + " already exists.");
        }
        Category category = budget.addCategory(name.getValue(), limit.getValue());
        return saveThen(OperationResult.success("Category " + category.getName() + " created with a limit of "
                + Money.format(category.getLimit()) + ".", category.getStatus()));
    }

    /**
     * Changes the limit of a category (function F2). A warning is returned if the new
     * limit puts the category near or over its limit.
     *
     * @param categoryName the category to change
     * @param limitText    the new limit typed by the user
     * @return the outcome, with a message for the user
     */
    public OperationResult changeLimit(String categoryName, String limitText) {
        Optional<Category> category = budget.getCategory(categoryName);
        if (category.isEmpty()) {
            return OperationResult.error("Please choose an existing category.");
        }
        ValidationResult<BigDecimal> limit = validator.validateLimit(limitText);
        if (!limit.isValid()) {
            return OperationResult.error(limit.getErrorMessage());
        }
        budget.changeLimit(category.get().getName(), limit.getValue());
        return saveThen(describeStatus("Limit for " + category.get().getName() + " changed to "
                + Money.format(limit.getValue()) + ".", category.get()));
    }

    /**
     * Deletes a category and all of its expenses (function F2).
     *
     * @param categoryName the category to delete
     * @return the outcome, with a message for the user
     */
    public OperationResult deleteCategory(String categoryName) {
        Optional<Category> category = budget.getCategory(categoryName);
        if (category.isEmpty()) {
            return OperationResult.error("Please choose an existing category.");
        }
        int removed = budget.deleteCategory(category.get().getName());
        return saveThen(OperationResult.success("Category " + category.get().getName() + " deleted"
                + (removed == 0 ? "." : " along with " + removed + " expense" + (removed == 1 ? "." : "s.")), null));
    }

    // -------------------------------------------------------------------- expenses

    /**
     * Records an expense (use case UC2, functions F3, F5, F7 and F8).
     *
     * <p>The checks are made in a fixed order, which is the order of the conditions in
     * the decision table in TESTING.md. The first check that fails decides the error
     * message, and nothing is changed.</p>
     *
     * @param amountText      the amount typed by the user
     * @param dateText        the date typed by the user
     * @param categoryText    the category chosen by the user
     * @param descriptionText the optional description typed by the user
     * @return the outcome, which is a warning when the category reaches 80 percent of
     *         its limit or goes over it
     */
    public OperationResult recordExpense(String amountText, String dateText, String categoryText,
                                         String descriptionText) {
        ValidationResult<BigDecimal> amount = validator.validateAmount(amountText);
        if (!amount.isValid()) {
            return OperationResult.error(amount.getErrorMessage());
        }
        ValidationResult<LocalDate> date = validator.validateDate(dateText);
        if (!date.isValid()) {
            return OperationResult.error(date.getErrorMessage());
        }
        ValidationResult<String> categoryName = validator.validateCategoryName(categoryText);
        if (!categoryName.isValid()) {
            return OperationResult.error(categoryName.getErrorMessage());
        }
        Optional<Category> category = budget.getCategory(categoryName.getValue());
        if (category.isEmpty()) {
            return OperationResult.error("The category " + categoryName.getValue()
                    + " does not exist. Please create it first.");
        }
        ValidationResult<String> description = validator.validateDescription(descriptionText);
        if (!description.isValid()) {
            return OperationResult.error(description.getErrorMessage());
        }
        budget.recordExpense(new Expense(amount.getValue(), date.getValue(),
                category.get().getName(), description.getValue()));
        return saveThen(describeStatus("Expense of " + Money.format(amount.getValue()) + " recorded in "
                + category.get().getName() + ".", category.get()));
    }

    /**
     * Edits an existing expense (use case UC3, functions F4 and F5).
     *
     * @param id              the id of the expense to edit
     * @param amountText      the new amount
     * @param dateText        the new date
     * @param categoryText    the new category
     * @param descriptionText the new description
     * @return the outcome, with a warning if the expense's category is now near or over its limit
     */
    public OperationResult editExpense(int id, String amountText, String dateText, String categoryText,
                                       String descriptionText) {
        if (budget.getExpense(id).isEmpty()) {
            return OperationResult.error("Please choose an existing expense.");
        }
        ValidationResult<BigDecimal> amount = validator.validateAmount(amountText);
        if (!amount.isValid()) {
            return OperationResult.error(amount.getErrorMessage());
        }
        ValidationResult<LocalDate> date = validator.validateDate(dateText);
        if (!date.isValid()) {
            return OperationResult.error(date.getErrorMessage());
        }
        ValidationResult<String> categoryName = validator.validateCategoryName(categoryText);
        if (!categoryName.isValid()) {
            return OperationResult.error(categoryName.getErrorMessage());
        }
        Optional<Category> category = budget.getCategory(categoryName.getValue());
        if (category.isEmpty()) {
            return OperationResult.error("The category " + categoryName.getValue() + " does not exist.");
        }
        ValidationResult<String> description = validator.validateDescription(descriptionText);
        if (!description.isValid()) {
            return OperationResult.error(description.getErrorMessage());
        }
        budget.editExpense(id, new Expense(amount.getValue(), date.getValue(), category.get().getName(),
                description.getValue()));
        return saveThen(describeStatus("Expense updated.", category.get()));
    }

    /**
     * Deletes an expense and returns its amount to its category (use case UC3, function F4).
     *
     * @param id the id of the expense to delete
     * @return the outcome, with the new status of the expense's category
     */
    public OperationResult deleteExpense(int id) {
        Optional<Expense> expense = budget.getExpense(id);
        if (expense.isEmpty()) {
            return OperationResult.error("Please choose an existing expense.");
        }
        budget.deleteExpense(id);
        Category category = budget.getCategory(expense.get().getCategoryName()).orElseThrow();
        return saveThen(describeStatus("Expense deleted.", category));
    }

    // ------------------------------------------------------------------- queries

    /**
     * Returns one summary row per category (use case UC4, function F6).
     *
     * @return the category summaries, ordered by name
     */
    public List<CategorySummary> getSummaries() {
        List<CategorySummary> summaries = new ArrayList<>();
        for (Category category : budget.getCategories()) {
            summaries.add(CategorySummary.of(category));
        }
        return summaries;
    }

    /**
     * Returns the names of every category, ordered by name.
     *
     * @return the category names
     */
    public List<String> getCategoryNames() {
        List<String> names = new ArrayList<>();
        for (Category category : budget.getCategories()) {
            names.add(category.getName());
        }
        return names;
    }

    /**
     * Lists expenses, optionally filtered by category and by date (use case UC4, function F9).
     *
     * @param categoryName the category to show, or null or blank for every category
     * @param fromText     the earliest date to show, or blank for no start date
     * @param toText       the latest date to show, or blank for no end date
     * @return the matching expenses, or an error message if a date is not valid
     */
    public ExpenseListResult listExpenses(String categoryName, String fromText, String toText) {
        ValidationResult<LocalDate> from = validator.validateFilterDate(fromText);
        if (!from.isValid()) {
            return new ExpenseListResult(List.of(), from.getErrorMessage());
        }
        ValidationResult<LocalDate> to = validator.validateFilterDate(toText);
        if (!to.isValid()) {
            return new ExpenseListResult(List.of(), to.getErrorMessage());
        }
        if (from.getValue() != null && to.getValue() != null && from.getValue().isAfter(to.getValue())) {
            return new ExpenseListResult(List.of(), "The start date must not be after the end date.");
        }
        String category = categoryName == null || categoryName.isBlank() ? null : categoryName;
        return new ExpenseListResult(budget.findExpenses(category, from.getValue(), to.getValue()), null);
    }

    /**
     * Finds one expense, for example to fill in the edit form.
     *
     * @param id the expense id
     * @return the expense, if it exists
     */
    public Optional<Expense> getExpense(int id) {
        return budget.getExpense(id);
    }

    /**
     * Returns today's date as text, which the view uses as the default expense date.
     *
     * @return today's date in the format YYYY-MM-DD
     */
    public String todayText() {
        return validator.today().format(InputValidator.DATE_FORMAT);
    }

    // -------------------------------------------------------------------- helpers

    /**
     * Builds the message shown after a change, turning it into a warning when the
     * category is near or over its limit (function F7).
     */
    private static OperationResult describeStatus(String prefix, Category category) {
        BudgetStatus status = category.getStatus();
        switch (status) {
            case OVER_LIMIT:
                return OperationResult.warning(prefix + " Warning, " + category.getName()
                        + " is over its limit by " + Money.format(category.getRemaining().negate()) + ".", status);
            case NEAR_LIMIT:
                return OperationResult.warning(prefix + " Warning, " + category.getName() + " has used "
                        + category.getPercentUsed() + " percent of its limit, with "
                        + Money.format(category.getRemaining()) + " left.", status);
            default:
                return OperationResult.success(prefix + " " + category.getName() + " has "
                        + Money.format(category.getRemaining()) + " left.", status);
        }
    }

    /**
     * Saves the budget and returns the given result. If saving fails, the change stays
     * in memory for this session, and the user is told that it was not saved.
     */
    private OperationResult saveThen(OperationResult result) {
        try {
            repository.save(budget);
            return result;
        } catch (RepositoryException e) {
            return OperationResult.error(result.getMessage()
                    + " However, the change could not be saved to disk. " + e.getMessage());
        }
    }
}
