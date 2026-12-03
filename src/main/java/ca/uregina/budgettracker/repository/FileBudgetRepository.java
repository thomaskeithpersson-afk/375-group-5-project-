package ca.uregina.budgettracker.repository;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

import ca.uregina.budgettracker.model.Budget;
import ca.uregina.budgettracker.model.Category;
import ca.uregina.budgettracker.model.Expense;

/**
 * Stores the budget in a plain text file on the user's own computer (function F10,
 * constraints C2 and C6). Nothing is ever sent over a network.
 *
 * <p>Each line of the file is one record. Text fields are URL encoded so that commas,
 * quotes and line breaks typed by the user cannot break the format.</p>
 *
 * <pre>
 * CATEGORY,Groceries,400.00
 * EXPENSE,25.50,2026-12-01,Groceries,Milk%20and%20bread
 * </pre>
 */
public class FileBudgetRepository implements BudgetRepository {

    private static final String HEADER = "# Budget Expense Tracker data file, version 1";
    private static final String CATEGORY = "CATEGORY";
    private static final String EXPENSE = "EXPENSE";

    private final Path file;

    /**
     * Creates a repository that reads and writes the given file.
     *
     * @param file the data file, which does not need to exist yet
     */
    public FileBudgetRepository(Path file) {
        if (file == null) {
            throw new IllegalArgumentException("A data file path is required.");
        }
        this.file = file;
    }

    @Override
    public Budget load() {
        Budget budget = new Budget();
        if (!Files.exists(file)) {
            return budget;
        }
        List<String> lines;
        try {
            lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RepositoryException("The data file could not be read.", e);
        }
        int lineNumber = 0;
        for (String line : lines) {
            lineNumber++;
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            try {
                readRecord(budget, line);
            } catch (IllegalArgumentException | DateTimeParseException e) {
                throw new RepositoryException(
                        "The data file is damaged at line " + lineNumber + ": " + e.getMessage(), e);
            }
        }
        return budget;
    }

    @Override
    public void save(Budget budget) {
        if (budget == null) {
            throw new IllegalArgumentException("A budget is required.");
        }
        List<String> lines = new ArrayList<>();
        lines.add(HEADER);
        for (Category category : budget.getCategories()) {
            lines.add(String.join(",", CATEGORY, encode(category.getName()),
                    category.getLimit().toPlainString()));
        }
        for (Expense expense : budget.getExpenses()) {
            lines.add(String.join(",", EXPENSE, expense.getAmount().toPlainString(),
                    expense.getDate().toString(), encode(expense.getCategoryName()),
                    encode(expense.getDescription())));
        }
        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            // Write to a temporary file first and then move it into place, so a crash
            // part way through saving cannot leave a half written data file.
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.write(temp, lines, StandardCharsets.UTF_8);
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new RepositoryException("The data file could not be saved.", e);
        }
    }

    /** Returns the path of the data file. */
    public Path getFile() {
        return file;
    }

    private static void readRecord(Budget budget, String line) {
        String[] fields = line.split(",", -1);
        switch (fields[0]) {
            case CATEGORY:
                requireFieldCount(fields, 3);
                budget.addCategory(decode(fields[1]), new BigDecimal(fields[2]));
                break;
            case EXPENSE:
                requireFieldCount(fields, 5);
                budget.recordExpense(new Expense(new BigDecimal(fields[1]), LocalDate.parse(fields[2]),
                        decode(fields[3]), decode(fields[4])));
                break;
            default:
                throw new IllegalArgumentException("unknown record type " + fields[0]);
        }
    }

    private static void requireFieldCount(String[] fields, int expected) {
        if (fields.length != expected) {
            throw new IllegalArgumentException("expected " + expected + " fields but found " + fields.length);
        }
    }

    private static String encode(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8);
    }

    private static String decode(String text) {
        return URLDecoder.decode(text, StandardCharsets.UTF_8);
    }
}
