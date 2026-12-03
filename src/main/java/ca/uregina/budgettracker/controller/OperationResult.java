package ca.uregina.budgettracker.controller;

import ca.uregina.budgettracker.model.BudgetStatus;

/**
 * What happened when the user asked the controller to do something. The view shows the
 * message, and uses the kind to decide whether to show it as information, a warning,
 * or an error.
 */
public final class OperationResult {

    /** The kind of message produced by an operation. */
    public enum Kind {
        /** The operation worked and there is nothing to warn about. */
        SUCCESS,
        /** The operation worked, but a category has reached 80 percent of its limit or passed it. */
        WARNING,
        /** The operation was rejected and nothing was changed. */
        ERROR
    }

    private final Kind kind;
    private final String message;
    private final BudgetStatus status;

    private OperationResult(Kind kind, String message, BudgetStatus status) {
        this.kind = kind;
        this.message = message;
        this.status = status;
    }

    static OperationResult success(String message, BudgetStatus status) {
        return new OperationResult(Kind.SUCCESS, message, status);
    }

    static OperationResult warning(String message, BudgetStatus status) {
        return new OperationResult(Kind.WARNING, message, status);
    }

    static OperationResult error(String message) {
        return new OperationResult(Kind.ERROR, message, null);
    }

    /** Returns the kind of result. */
    public Kind getKind() {
        return kind;
    }

    /**
     * Returns true when the operation was carried out, whether or not it produced a warning.
     *
     * @return true unless the operation was rejected
     */
    public boolean isSuccessful() {
        return kind != Kind.ERROR;
    }

    /** Returns the message for the user. */
    public String getMessage() {
        return message;
    }

    /**
     * Returns the status of the affected category after the operation, or null when
     * the operation was rejected or did not involve one category.
     *
     * @return the category status, or null
     */
    public BudgetStatus getStatus() {
        return status;
    }

    @Override
    public String toString() {
        return kind + ": " + message;
    }
}
