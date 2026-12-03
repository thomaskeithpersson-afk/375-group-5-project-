package ca.uregina.budgettracker.controller;

import java.math.BigDecimal;

import ca.uregina.budgettracker.model.BudgetStatus;
import ca.uregina.budgettracker.model.Category;

/**
 * A read only snapshot of one category, used by the view to fill the summary table
 * (function F6). The view never receives the model objects themselves, so it cannot
 * change the budget without going through the controller.
 *
 * @param name        the category name
 * @param limit       the spending limit
 * @param spent       the amount spent so far
 * @param remaining   the money left, which is negative when over the limit
 * @param percentUsed the percentage of the limit spent
 * @param status      the category status
 */
public record CategorySummary(String name, BigDecimal limit, BigDecimal spent, BigDecimal remaining,
                              int percentUsed, BudgetStatus status) {

    static CategorySummary of(Category category) {
        return new CategorySummary(category.getName(), category.getLimit(), category.getSpent(),
                category.getRemaining(), category.getPercentUsed(), category.getStatus());
    }
}
