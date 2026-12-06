package com.delta.bank.ui.screens;

import com.delta.bank.model.Account;
import com.delta.bank.model.AccountStatus;
import com.delta.bank.ui.AppContext;
import com.delta.bank.ui.Theme;
import com.delta.bank.ui.components.Btn;
import com.delta.bank.ui.components.Card;
import com.delta.bank.ui.components.Inputs;
import com.delta.bank.ui.components.Select;
import com.delta.bank.ui.components.Tables;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The account register: search, filter, and act on a row.
 *
 * <p>Replaces two screens from the original — a "View accounts" table that was never
 * populated and a "Search" screen whose Search button did nothing — with one list that is
 * filtered as you type.</p>
 */
public final class AccountsScreen extends Screen {

    private static final long serialVersionUID = 1L;

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM yyyy");

    private final Inputs.Text query = Inputs.text().placeholder("Search name, number, email or phone");
    private final Select<String> filter = new Select<>(new String[]{"All accounts", "Active", "Frozen", "Closed"});
    private final AccountsModel model = new AccountsModel();
    private final JTable table = new JTable(model);
    private final JLabel count = new JLabel();
    private final JLabel selectionHint = new JLabel();

    private final Btn editButton;
    private final Btn freezeButton;
    private final Btn closeButton;
    private final Btn transactButton;
    private final Btn historyButton;
    private final Btn sampleButton;

    public AccountsScreen(AppContext ctx) {
        super(ctx, "Accounts", "");

        sampleButton = Btn.secondary("Load sample accounts").onClick(e -> loadSample());
        headerAction(sampleButton);
        headerAction(Btn.primary("Open an account")
                .onClick(e -> ctx.nav().go(AppContext.OPEN_ACCOUNT)));

        query.setPreferredSize(new Dimension(340, 40));
        query.setMaximumSize(new Dimension(340, 40));
        query.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { refresh(); }
            @Override public void removeUpdate(DocumentEvent e) { refresh(); }
            @Override public void changedUpdate(DocumentEvent e) { refresh(); }
        });

        filter.setPreferredSize(new Dimension(160, 40));
        filter.setMaximumSize(new Dimension(160, 40));
        filter.addActionListener(e -> refresh());

        count.setFont(Theme.SMALL);
        count.setForeground(Theme.INK_FAINT);

        selectionHint.setFont(Theme.SMALL);
        selectionHint.setForeground(Theme.INK_FAINT);

        transactButton = Btn.secondary("Deposit / withdraw").compact()
                .onClick(e -> selected().ifPresent(a -> ctx.nav().transactFor(a.number())));
        historyButton = Btn.secondary("Statement").compact()
                .onClick(e -> selected().ifPresent(a -> ctx.nav().historyFor(a.number())));
        editButton = Btn.secondary("Edit details").compact()
                .onClick(e -> selected().ifPresent(this::editDetails));
        freezeButton = Btn.secondary("Freeze").compact()
                .onClick(e -> selected().ifPresent(this::toggleFrozen));
        closeButton = Btn.danger("Close account").compact()
                .onClick(e -> selected().ifPresent(this::closeAccount));

        // Two rows rather than one: search plus five action buttons on a single line
        // truncated the search field and collided the count with the buttons.
        JPanel searchRow = new JPanel();
        searchRow.setOpaque(false);
        searchRow.setLayout(new BoxLayout(searchRow, BoxLayout.X_AXIS));
        searchRow.setAlignmentX(LEFT_ALIGNMENT);
        searchRow.add(query);
        searchRow.add(Box.createHorizontalStrut(Theme.SPACE_2));
        searchRow.add(filter);
        searchRow.add(Box.createHorizontalStrut(Theme.SPACE_3));
        searchRow.add(count);
        searchRow.add(Box.createHorizontalGlue());
        searchRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        JPanel actionRow = new JPanel();
        actionRow.setOpaque(false);
        actionRow.setLayout(new BoxLayout(actionRow, BoxLayout.X_AXIS));
        actionRow.setAlignmentX(LEFT_ALIGNMENT);
        actionRow.add(selectionHint);
        actionRow.add(Box.createHorizontalGlue());
        actionRow.add(transactButton);
        actionRow.add(Box.createHorizontalStrut(Theme.SPACE_2));
        actionRow.add(historyButton);
        actionRow.add(Box.createHorizontalStrut(Theme.SPACE_2));
        actionRow.add(editButton);
        actionRow.add(Box.createHorizontalStrut(Theme.SPACE_2));
        actionRow.add(freezeButton);
        actionRow.add(Box.createHorizontalStrut(Theme.SPACE_2));
        actionRow.add(closeButton);
        actionRow.setBorder(BorderFactory.createEmptyBorder(Theme.SPACE_3, 0, 0, 0));
        actionRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));

        JPanel toolbar = new JPanel();
        toolbar.setOpaque(false);
        toolbar.setLayout(new BoxLayout(toolbar, BoxLayout.Y_AXIS));
        toolbar.add(searchRow);
        toolbar.add(actionRow);
        toolbar.setBorder(BorderFactory.createEmptyBorder(0, 0, Theme.SPACE_4, 0));

        Tables.style(table);
        table.getSelectionModel().addListSelectionListener(e -> syncButtons());
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    selected().ifPresent(a -> ctx.nav().transactFor(a.number()));
                }
            }
        });

        Card panel = new Card();
        panel.setLayout(new BorderLayout());
        panel.pad(Theme.SPACE_5, Theme.SPACE_5, Theme.SPACE_5, Theme.SPACE_5);
        panel.add(toolbar, BorderLayout.NORTH);
        panel.add(Tables.scroll(table), BorderLayout.CENTER);

        setBody(panel);
        syncButtons();
    }

    @Override
    public String id() {
        return AppContext.ACCOUNTS;
    }

    @Override
    public void onShow() {
        refresh();
    }

    private void refresh() {
        List<Account> rows = new ArrayList<>(ctx.bank().search(query.getText()));
        String want = String.valueOf(filter.getSelectedItem());
        rows.removeIf(account -> switch (want) {
            case "Active" -> account.status() != AccountStatus.ACTIVE;
            case "Frozen" -> account.status() != AccountStatus.FROZEN;
            case "Closed" -> account.status() != AccountStatus.CLOSED;
            default -> false;
        });

        long selectedNumber = selected().map(Account::number).orElse(-1L);
        model.setRows(rows);
        count.setText(rows.size() + (rows.size() == 1 ? " account" : " accounts"));

        applyColumnStyles();
        reselect(selectedNumber);
        syncButtons();
        // Only offered while the register is completely empty, so sample records can never
        // be mixed into real ones.
        sampleButton.setVisible(ctx.bank().allAccounts().isEmpty());
        setSubtitle(rows.isEmpty() && query.getText().isBlank()
                ? "No accounts yet. Open one, or load a sample branch to explore the terminal."
                : "Every account the bank holds, searchable as you type.");
    }

    private void loadSample() {
        attempt(() -> {
            int created = com.delta.bank.service.DemoData.seed(ctx.bank());
            refresh();
            banner.success(created == 0
                    ? "The bank already holds accounts, so nothing was added."
                    : "Loaded a sample branch: " + created + " accounts with about four "
                      + "months of activity.");
        });
    }

    private void applyColumnStyles() {
        if (table.getColumnModel().getColumnCount() < AccountsModel.COLUMNS.length) {
            return;
        }
        Tables.width(table, 0, 150, 140);
        Tables.width(table, 1, 230, 150);
        Tables.width(table, 2, 110, 90);
        Tables.width(table, 3, 110, 100);
        Tables.width(table, 4, 140, 120);
        Tables.width(table, 5, 150, 120);
        Tables.identifierColumn(table, 0);
        Tables.statusColumn(table, 3);
        Tables.numericColumn(table, 5);
    }

    private void reselect(long accountNumber) {
        for (int row = 0; row < model.getRowCount(); row++) {
            if (model.rowAt(row).number() == accountNumber) {
                int view = table.convertRowIndexToView(row);
                table.setRowSelectionInterval(view, view);
                return;
            }
        }
        table.clearSelection();
    }

    private Optional<Account> selected() {
        int view = table.getSelectedRow();
        if (view < 0) {
            return Optional.empty();
        }
        return Optional.of(model.rowAt(table.convertRowIndexToModel(view)));
    }

    /** Only offer actions that make sense for the selected row. */
    private void syncButtons() {
        Optional<Account> account = selected();
        boolean any = account.isPresent();
        boolean open = account.map(a -> a.status() != AccountStatus.CLOSED).orElse(false);
        boolean active = account.map(Account::isActive).orElse(false);

        transactButton.setEnabled(active);
        historyButton.setEnabled(any);
        editButton.setEnabled(open);
        freezeButton.setEnabled(open);
        closeButton.setEnabled(open);
        freezeButton.setText(account.map(a -> a.status() == AccountStatus.FROZEN)
                                    .orElse(false) ? "Unfreeze" : "Freeze");
        selectionHint.setText(account
                .map(a -> "Selected: " + a.holderName() + "  ·  " + a.formattedNumber())
                .orElse("Select a row to act on an account."));
    }

    private void editDetails(Account account) {
        EditAccountDialog dialog = new EditAccountDialog(
                javax.swing.SwingUtilities.getWindowAncestor(this), ctx, account);
        dialog.setVisible(true);
        if (dialog.wasSaved()) {
            banner.success("Updated the contact details on account " + account.number() + ".");
            refresh();
        }
    }

    private void toggleFrozen(Account account) {
        attempt(() -> {
            boolean freeze = account.status() != AccountStatus.FROZEN;
            ctx.bank().setFrozen(account.number(), freeze);
            banner.success("Account " + account.number() + " is now "
                    + (freeze ? "frozen — it cannot transact until it is unfrozen."
                              : "active again."));
            refresh();
        });
    }

    private void closeAccount(Account account) {
        ConfirmDialog confirm = new ConfirmDialog(
                javax.swing.SwingUtilities.getWindowAncestor(this),
                "Close account " + account.number() + "?",
                account.balance().isPositive()
                        ? account.holderName() + " will be paid out "
                          + account.balance().withSymbol()
                          + " and the account will be marked closed. This cannot be undone."
                        : account.holderName() + "'s account will be marked closed. "
                          + "This cannot be undone.",
                "Close account");
        confirm.setVisible(true);
        if (!confirm.confirmed()) {
            return;
        }
        attempt(() -> {
            var payout = ctx.bank().closeAccount(account.number());
            banner.success(payout
                    .map(t -> "Account closed. " + t.amount().withSymbol() + " paid out.")
                    .orElse("Account closed. The balance was already zero."));
            refresh();
        });
    }

    /** Adapts the account list to a {@link JTable}. */
    private static final class AccountsModel extends AbstractTableModel {

        private static final long serialVersionUID = 1L;

        private static final String[] COLUMNS =
                {"Account no.", "Account holder", "Type", "Status", "Opened", "Balance"};

        private List<Account> rows = List.of();

        void setRows(List<Account> rows) {
            this.rows = rows;
            fireTableDataChanged();
        }

        Account rowAt(int index) {
            return rows.get(index);
        }

        @Override
        public int getRowCount() {
            return rows.size();
        }

        @Override
        public int getColumnCount() {
            return COLUMNS.length;
        }

        @Override
        public String getColumnName(int column) {
            return COLUMNS[column];
        }

        @Override
        public Class<?> getColumnClass(int column) {
            return column == 3 ? AccountStatus.class : String.class;
        }

        @Override
        public Object getValueAt(int row, int column) {
            Account account = rows.get(row);
            return switch (column) {
                case 0 -> Long.toString(account.number());
                case 1 -> account.holderName();
                case 2 -> account.type().label();
                case 3 -> account.status();
                case 4 -> account.openedOn().format(DAY);
                case 5 -> account.balance().formatted();
                default -> "";
            };
        }
    }
}
