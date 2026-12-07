package ca.uregina.budgettracker.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import ca.uregina.budgettracker.controller.BudgetController;
import ca.uregina.budgettracker.controller.CategorySummary;
import ca.uregina.budgettracker.controller.ExpenseListResult;
import ca.uregina.budgettracker.controller.OperationResult;
import ca.uregina.budgettracker.model.BudgetStatus;
import ca.uregina.budgettracker.model.Expense;
import ca.uregina.budgettracker.model.Money;

/**
 * The view of the Model View Controller architecture: the main application window.
 *
 * <p>This class only displays data and forwards what the user typed to the
 * {@link BudgetController}. It contains no validation and no budget rules, which is
 * why it is excluded from the coverage measurement and tested manually through the use
 * cases instead (see TESTING.md).</p>
 */
public final class BudgetView extends JFrame {

    private static final long serialVersionUID = 1L;
    private static final String ALL_CATEGORIES = "All categories";
    private static final Color UNDER_COLOUR = new Color(0x1B7F3B);
    private static final Color NEAR_COLOUR = new Color(0xB35C00);
    private static final Color OVER_COLOUR = new Color(0xC62828);

    private final transient BudgetController controller;

    // Summary of categories (function F6).
    private final DefaultTableModel summaryModel = readOnlyModel(
            "Category", "Limit", "Spent", "Remaining", "Used", "Status");
    private final JTable summaryTable = new JTable(summaryModel);

    // New category form (function F1).
    private final JTextField categoryNameField = new JTextField(14);
    private final JTextField categoryLimitField = new JTextField(14);

    // Record expense form (function F3).
    private final JTextField amountField = new JTextField(14);
    private final JTextField dateField = new JTextField(14);
    private final JComboBox<String> expenseCategoryBox = new JComboBox<>();
    private final JTextField descriptionField = new JTextField(14);

    // Expense list and filter (function F9).
    private final DefaultTableModel expenseModel = readOnlyModel("ID", "Date", "Category", "Amount", "Description");
    private final JTable expenseTable = new JTable(expenseModel);
    private final JComboBox<String> filterCategoryBox = new JComboBox<>();
    private final JTextField filterFromField = new JTextField(9);
    private final JTextField filterToField = new JTextField(9);

    private final JLabel statusBar = new JLabel(" ");

    /**
     * Builds the window.
     *
     * @param controller the controller that every user action is sent to
     */
    public BudgetView(BudgetController controller) {
        super("Budget Expense Tracker");
        this.controller = controller;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(980, 640));

        JPanel forms = new JPanel();
        forms.setLayout(new BoxLayout(forms, BoxLayout.Y_AXIS));
        forms.add(buildCategoryForm());
        forms.add(Box.createVerticalStrut(8));
        forms.add(buildExpenseForm());
        forms.add(Box.createVerticalGlue());

        JSplitPane tables = new JSplitPane(JSplitPane.VERTICAL_SPLIT, buildSummaryPanel(), buildExpensePanel());
        tables.setResizeWeight(0.45);

        JPanel content = new JPanel(new BorderLayout(10, 10));
        content.setBorder(BorderFactory.createEmptyBorder(10, 10, 6, 10));
        content.add(forms, BorderLayout.WEST);
        content.add(tables, BorderLayout.CENTER);
        statusBar.setBorder(BorderFactory.createEmptyBorder(4, 2, 0, 2));
        content.add(statusBar, BorderLayout.SOUTH);
        setContentPane(content);

        dateField.setText(controller.todayText());
        refresh();
        setSize(1040, 680);
        setLocationRelativeTo(null);
    }

    // ------------------------------------------------------------------ layout

    private JPanel buildCategoryForm() {
        JButton addButton = new JButton("Add category");
        addButton.addActionListener(e -> {
            OperationResult result = controller.createCategory(categoryNameField.getText(), categoryLimitField.getText());
            if (show(result)) {
                categoryNameField.setText("");
                categoryLimitField.setText("");
            }
        });
        return form("New category", addButton,
                new JLabel("Name"), categoryNameField,
                new JLabel("Limit ($)"), categoryLimitField);
    }

    private JPanel buildExpenseForm() {
        JButton recordButton = new JButton("Record expense");
        recordButton.addActionListener(e -> {
            OperationResult result = controller.recordExpense(amountField.getText(), dateField.getText(),
                    (String) expenseCategoryBox.getSelectedItem(), descriptionField.getText());
            if (show(result)) {
                amountField.setText("");
                descriptionField.setText("");
                dateField.setText(controller.todayText());
            }
        });
        return form("Record expense", recordButton,
                new JLabel("Amount ($)"), amountField,
                new JLabel("Date (YYYY-MM-DD)"), dateField,
                new JLabel("Category"), expenseCategoryBox,
                new JLabel("Description (optional)"), descriptionField);
    }

    private JPanel buildSummaryPanel() {
        summaryTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        summaryTable.getColumnModel().getColumn(5).setCellRenderer(new StatusRenderer());

        JButton changeLimitButton = new JButton("Change limit");
        changeLimitButton.addActionListener(e -> changeSelectedLimit());
        JButton deleteCategoryButton = new JButton("Delete category");
        deleteCategoryButton.addActionListener(e -> deleteSelectedCategory());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        buttons.add(changeLimitButton);
        buttons.add(Box.createHorizontalStrut(6));
        buttons.add(deleteCategoryButton);

        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setBorder(BorderFactory.createTitledBorder("Budget summary"));
        panel.add(new JScrollPane(summaryTable), BorderLayout.CENTER);
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildExpensePanel() {
        expenseTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        expenseTable.getColumnModel().getColumn(0).setMaxWidth(50);

        JButton filterButton = new JButton("Apply filter");
        filterButton.addActionListener(e -> refreshExpenses());
        JPanel filter = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        filter.add(new JLabel("Category"));
        filter.add(filterCategoryBox);
        filter.add(new JLabel("From"));
        filter.add(filterFromField);
        filter.add(new JLabel("To"));
        filter.add(filterToField);
        filter.add(filterButton);

        JButton editButton = new JButton("Edit expense");
        editButton.addActionListener(e -> editSelectedExpense());
        JButton deleteButton = new JButton("Delete expense");
        deleteButton.addActionListener(e -> deleteSelectedExpense());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        buttons.add(editButton);
        buttons.add(Box.createHorizontalStrut(6));
        buttons.add(deleteButton);

        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setBorder(BorderFactory.createTitledBorder("Expenses"));
        panel.add(filter, BorderLayout.NORTH);
        panel.add(new JScrollPane(expenseTable), BorderLayout.CENTER);
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    // ------------------------------------------------------------------ actions

    private void changeSelectedLimit() {
        String category = selectedCategory();
        if (category == null) {
            return;
        }
        String newLimit = JOptionPane.showInputDialog(this, "New limit for " + category + " ($)",
                "Change limit", JOptionPane.QUESTION_MESSAGE);
        if (newLimit != null) {
            show(controller.changeLimit(category, newLimit));
        }
    }

    private void deleteSelectedCategory() {
        String category = selectedCategory();
        if (category == null) {
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this,
                "Delete " + category + " and all of its expenses?", "Delete category", JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            show(controller.deleteCategory(category));
        }
    }

    private void editSelectedExpense() {
        Integer id = selectedExpenseId();
        if (id == null) {
            return;
        }
        Expense expense = controller.getExpense(id).orElse(null);
        if (expense == null) {
            return;
        }
        JTextField amount = new JTextField(expense.getAmount().toPlainString());
        JTextField date = new JTextField(expense.getDate().toString());
        JComboBox<String> category = new JComboBox<>(controller.getCategoryNames().toArray(new String[0]));
        category.setSelectedItem(expense.getCategoryName());
        JTextField description = new JTextField(expense.getDescription());

        JPanel panel = new JPanel(new GridLayout(0, 2, 6, 6));
        panel.add(new JLabel("Amount ($)"));
        panel.add(amount);
        panel.add(new JLabel("Date (YYYY-MM-DD)"));
        panel.add(date);
        panel.add(new JLabel("Category"));
        panel.add(category);
        panel.add(new JLabel("Description"));
        panel.add(description);

        int answer = JOptionPane.showConfirmDialog(this, panel, "Edit expense #" + id,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (answer == JOptionPane.OK_OPTION) {
            show(controller.editExpense(id, amount.getText(), date.getText(),
                    (String) category.getSelectedItem(), description.getText()));
        }
    }

    private void deleteSelectedExpense() {
        Integer id = selectedExpenseId();
        if (id == null) {
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this, "Delete expense #" + id + "?", "Delete expense",
                JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            show(controller.deleteExpense(id));
        }
    }

    // ------------------------------------------------------------------ display

    /**
     * Shows the result of an action and refreshes the tables. Warnings and errors are
     * shown in a dialog so the user cannot miss them (function F7).
     *
     * <p>The tables are refreshed before any dialog opens, so the summary behind a
     * warning already shows the new totals and status.</p>
     *
     * @return true when the action was carried out
     */
    private boolean show(OperationResult result) {
        refresh();
        statusBar.setText(result.getMessage());
        switch (result.getKind()) {
            case ERROR:
                statusBar.setForeground(OVER_COLOUR);
                JOptionPane.showMessageDialog(this, result.getMessage(), "Please check your input",
                        JOptionPane.ERROR_MESSAGE);
                break;
            case WARNING:
                statusBar.setForeground(NEAR_COLOUR);
                JOptionPane.showMessageDialog(this, result.getMessage(), "Budget warning",
                        JOptionPane.WARNING_MESSAGE);
                break;
            default:
                statusBar.setForeground(UNDER_COLOUR);
                break;
        }
        return result.isSuccessful();
    }

    private void refresh() {
        summaryModel.setRowCount(0);
        for (CategorySummary summary : controller.getSummaries()) {
            summaryModel.addRow(new Object[] {
                summary.name(), Money.format(summary.limit()), Money.format(summary.spent()),
                Money.format(summary.remaining()), summary.percentUsed() + " %", summary.status()
            });
        }

        List<String> names = controller.getCategoryNames();
        Object chosen = expenseCategoryBox.getSelectedItem();
        expenseCategoryBox.setModel(new DefaultComboBoxModel<>(names.toArray(new String[0])));
        if (chosen != null && names.contains(chosen)) {
            expenseCategoryBox.setSelectedItem(chosen);
        }

        Object filterChoice = filterCategoryBox.getSelectedItem();
        DefaultComboBoxModel<String> filterModel = new DefaultComboBoxModel<>();
        filterModel.addElement(ALL_CATEGORIES);
        names.forEach(filterModel::addElement);
        filterCategoryBox.setModel(filterModel);
        if (filterChoice != null && (names.contains(filterChoice) || ALL_CATEGORIES.equals(filterChoice))) {
            filterCategoryBox.setSelectedItem(filterChoice);
        }
        refreshExpenses();
    }

    private void refreshExpenses() {
        String category = (String) filterCategoryBox.getSelectedItem();
        ExpenseListResult result = controller.listExpenses(ALL_CATEGORIES.equals(category) ? null : category,
                filterFromField.getText(), filterToField.getText());
        expenseModel.setRowCount(0);
        if (!result.isValid()) {
            statusBar.setForeground(OVER_COLOUR);
            statusBar.setText(result.errorMessage());
            return;
        }
        for (Expense expense : result.expenses()) {
            expenseModel.addRow(new Object[] {
                expense.getId(), expense.getDate(), expense.getCategoryName(),
                Money.format(expense.getAmount()), expense.getDescription()
            });
        }
    }

    private String selectedCategory() {
        int row = summaryTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a category in the summary table first.");
            return null;
        }
        return (String) summaryModel.getValueAt(row, 0);
    }

    private Integer selectedExpenseId() {
        int row = expenseTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select an expense in the list first.");
            return null;
        }
        return (Integer) expenseModel.getValueAt(row, 0);
    }

    // ------------------------------------------------------------------ helpers

    private static JPanel form(String title, JButton button, Component... labelsAndFields) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder(title));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 6, 3, 6);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridx = 0;
        c.gridy = 0;
        c.weightx = 1;
        for (Component component : labelsAndFields) {
            panel.add(component, c);
            c.gridy++;
        }
        c.insets = new Insets(8, 6, 6, 6);
        panel.add(button, c);
        panel.setMaximumSize(new Dimension(260, panel.getPreferredSize().height));
        return panel;
    }

    private static DefaultTableModel readOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    /** Colours the status column green, orange or red. */
    private static final class StatusRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            Component cell = super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            if (value instanceof BudgetStatus) {
                BudgetStatus status = (BudgetStatus) value;
                setText(status.getLabel());
                setFont(getFont().deriveFont(Font.BOLD));
                if (!selected) {
                    setForeground(status == BudgetStatus.OVER_LIMIT ? OVER_COLOUR
                            : status == BudgetStatus.NEAR_LIMIT ? NEAR_COLOUR : UNDER_COLOUR);
                }
            }
            return cell;
        }
    }
}
