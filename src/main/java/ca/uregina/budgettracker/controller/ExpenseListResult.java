package ca.uregina.budgettracker.controller;

import java.util.List;

import ca.uregina.budgettracker.model.Expense;

/**
 * The result of filtering the expense list (function F9). Either it holds the matching
 * expenses, or it holds an error message when a filter date was typed incorrectly.
 *
 * @param expenses     the matching expenses, empty when there is an error
 * @param errorMessage the problem with the filter, or null when the filter was valid
 */
public record ExpenseListResult(List<Expense> expenses, String errorMessage) {

    /** Returns true when the filter dates were valid. */
    public boolean isValid() {
        return errorMessage == null;
    }
}
