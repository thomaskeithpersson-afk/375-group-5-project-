package ca.uregina.budgettracker;

import java.nio.file.Path;
import java.time.Clock;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import ca.uregina.budgettracker.controller.BudgetController;
import ca.uregina.budgettracker.repository.FileBudgetRepository;
import ca.uregina.budgettracker.repository.RepositoryException;
import ca.uregina.budgettracker.view.BudgetView;

/**
 * Starts the Budget Expense Tracker.
 *
 * <p>This is the only place where the real parts are connected: the file repository,
 * the system clock, the controller and the window. Tests connect the same controller to
 * an in memory repository and a fixed clock instead.</p>
 *
 * <p>By default the data is stored in a folder called BudgetExpenseTracker inside the
 * user's home folder. A different data file can be given as the first argument.</p>
 */
public final class App {

    private App() {
        // Launcher class, never instantiated.
    }

    /**
     * Launches the application window.
     *
     * @param args optional path of the data file to use
     */
    public static void main(String[] args) {
        Path dataFile = args.length > 0
                ? Path.of(args[0])
                : Path.of(System.getProperty("user.home"), "BudgetExpenseTracker", "budget-data.txt");

        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // The default look and feel is fine if the system one is not available.
            }
            try {
                BudgetController controller = new BudgetController(
                        new FileBudgetRepository(dataFile), Clock.systemDefaultZone());
                new BudgetView(controller).setVisible(true);
            } catch (RepositoryException e) {
                JOptionPane.showMessageDialog(null, e.getMessage() + "\nData file: " + dataFile,
                        "Budget Expense Tracker", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
