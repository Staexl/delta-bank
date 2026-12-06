package com.delta.bank.ui.screens;

import com.delta.bank.model.Account;
import com.delta.bank.model.Transaction;
import com.delta.bank.model.TransactionType;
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
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * The ledger.
 *
 * <p>The original's history screen was a table containing four hard-coded rows of {@code
 * null} and no code that ever filled it. This one is the real ledger, filterable by account
 * and by kind, with a running total of what is on screen.</p>
 */
public final class HistoryScreen extends Screen {

    private static final long serialVersionUID = 1L;

    /** Compact on purpose: the full year in every row cost enough width to truncate the column. */
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("d MMM yy, HH:mm");

    private final Inputs.Text accountFilter =
            Inputs.text().placeholder("Filter by account number");
    private final Select<String> kindFilter;
    private final LedgerModel model = new LedgerModel();
    private final JTable table = new JTable(model);
    private final JLabel summary = new JLabel();

    public HistoryScreen(AppContext ctx) {
        super(ctx, "Ledger", "Every balance change the bank has recorded, newest first.");

        List<String> kinds = new ArrayList<>();
        kinds.add("All kinds");
        for (TransactionType type : TransactionType.values()) {
            kinds.add(type.label());
        }
        kindFilter = new Select<>(kinds.toArray(new String[0]));

        headerAction(Btn.secondary("Clear filters").onClick(e -> {
            accountFilter.setText("");
            kindFilter.setSelectedIndex(0);
            refresh();
        }));

        accountFilter.setPreferredSize(new Dimension(260, 40));
        accountFilter.setMaximumSize(new Dimension(260, 40));
        accountFilter.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { refresh(); }
            @Override public void removeUpdate(DocumentEvent e) { refresh(); }
            @Override public void changedUpdate(DocumentEvent e) { refresh(); }
        });

        kindFilter.setPreferredSize(new Dimension(180, 40));
        kindFilter.setMaximumSize(new Dimension(180, 40));
        kindFilter.addActionListener(e -> refresh());

        summary.setFont(Theme.SMALL);
        summary.setForeground(Theme.INK_FAINT);

        JPanel toolbar = new JPanel();
        toolbar.setOpaque(false);
        toolbar.setLayout(new BoxLayout(toolbar, BoxLayout.X_AXIS));
        toolbar.add(accountFilter);
        toolbar.add(Box.createHorizontalStrut(Theme.SPACE_2));
        toolbar.add(kindFilter);
        toolbar.add(Box.createHorizontalStrut(Theme.SPACE_3));
        toolbar.add(summary);
        toolbar.add(Box.createHorizontalGlue());
        toolbar.setBorder(BorderFactory.createEmptyBorder(0, 0, Theme.SPACE_4, 0));
        toolbar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        Tables.style(table);

        Card panel = new Card();
        panel.setLayout(new BorderLayout());
        panel.pad(Theme.SPACE_5, Theme.SPACE_5, Theme.SPACE_5, Theme.SPACE_5);
        panel.add(toolbar, BorderLayout.NORTH);
        panel.add(Tables.scroll(table), BorderLayout.CENTER);

        setBody(panel);
    }

    @Override
    public String id() {
        return AppContext.HISTORY;
    }

    @Override
    public void onShow() {
        refresh();
    }

    /** Opens the ledger already filtered to one account. */
    public void filterTo(long accountNumber) {
        accountFilter.setText(Long.toString(accountNumber));
        kindFilter.setSelectedIndex(0);
        refresh();
    }

    private void refresh() {
        String digits = accountFilter.getText().replaceAll("[^0-9]", "");
        String kind = String.valueOf(kindFilter.getSelectedItem());

        List<Transaction> rows = new ArrayList<>(ctx.bank().history());
        if (!digits.isEmpty()) {
            rows.removeIf(t -> !Long.toString(t.accountNumber()).contains(digits));
        }
        if (!"All kinds".equals(kind)) {
            rows.removeIf(t -> !t.type().label().equals(kind));
        }

        model.setRows(rows, ctx);
        applyColumnStyles();

        com.delta.bank.model.Money credited = com.delta.bank.model.Money.ZERO;
        com.delta.bank.model.Money debited = com.delta.bank.model.Money.ZERO;
        for (Transaction t : rows) {
            if (t.type().isCredit()) {
                credited = credited.plus(t.amount());
            } else {
                debited = debited.plus(t.amount());
            }
        }
        summary.setText(rows.size() + (rows.size() == 1 ? " entry" : " entries")
                + "   ·   in " + credited.withSymbol()
                + "   ·   out " + debited.withSymbol());
    }

    private void applyColumnStyles() {
        if (table.getColumnModel().getColumnCount() < LedgerModel.COLUMNS.length) {
            return;
        }
        // Minimum widths matter more than preferred ones here: without them the layout
        // divides the shortfall evenly and every column ends in an ellipsis.
        Tables.width(table, 0, 146, 140);   // must fit "3 Aug 26, 23:22"
        Tables.width(table, 1, 128, 124);
        Tables.width(table, 2, 150, 118);
        Tables.width(table, 3, 142, 136);   // must fit "Closing payout"
        Tables.width(table, 4, 240, 130);
        Tables.width(table, 5, 112, 106);
        Tables.width(table, 6, 112, 106);
        Tables.identifierColumn(table, 1);
        Tables.signedMoneyColumn(table, 5);
        Tables.numericColumn(table, 6);
    }

    private static final class LedgerModel extends AbstractTableModel {

        private static final long serialVersionUID = 1L;

        private static final String[] COLUMNS =
                {"When", "Account no.", "Holder", "Kind", "Description", "Amount", "Balance"};

        private List<Transaction> rows = List.of();
        private List<String> holders = List.of();

        void setRows(List<Transaction> rows, AppContext ctx) {
            this.rows = rows;
            this.holders = rows.stream()
                    .map(t -> ctx.bank().findAccount(t.accountNumber())
                                 .map(Account::holderName)
                                 .orElse("—"))
                    .toList();
            fireTableDataChanged();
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
        public Object getValueAt(int row, int column) {
            Transaction t = rows.get(row);
            return switch (column) {
                case 0 -> t.at().format(WHEN);
                case 1 -> Long.toString(t.accountNumber());
                case 2 -> holders.get(row);
                case 3 -> t.type().label();
                case 4 -> t.description();
                case 5 -> (t.type().isCredit() ? "+" : "-") + t.amount().formatted();
                case 6 -> t.balanceAfter().formatted();
                default -> "";
            };
        }
    }
}
