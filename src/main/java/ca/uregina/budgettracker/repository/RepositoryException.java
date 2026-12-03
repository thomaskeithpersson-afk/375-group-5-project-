package ca.uregina.budgettracker.repository;

/**
 * Thrown when the budget cannot be saved or loaded, for example because the data file
 * is damaged or the disk cannot be written.
 */
public class RepositoryException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** Creates an exception with a message for the user. */
    public RepositoryException(String message) {
        super(message);
    }

    /** Creates an exception with a message for the user and the error that caused it. */
    public RepositoryException(String message, Throwable cause) {
        super(message, cause);
    }
}
