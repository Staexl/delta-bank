package com.delta.bank.ui.screens;

import com.delta.bank.model.Account;
import com.delta.bank.model.Transaction;
import com.delta.bank.service.BankService;
import com.delta.bank.ui.AppContext;
import com.delta.bank.ui.Theme;
import com.delta.bank.ui.components.Btn;
import com.delta.bank.ui.components.Card;
import com.delta.bank.ui.components.StatTile;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Landing screen: the numbers that matter, then the last few movements. */
public final class DashboardScreen extends Screen {

    private static final long serialVersionUID = 1L;

    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("d MMM, HH:mm");
    private static final int RECENT_ROWS = 7;

    private final StatTile heldTile = new StatTile("Total held");
    private final StatTile accountsTile = new StatTile("Open accounts");
    private final StatTile inTile = new StatTile("Credited today");
    private final StatTile outTile = new StatTile("Debited today");
    private final JPanel recent = new JPanel();

    public DashboardScreen(AppContext ctx) {
        super(ctx, "Overview", "");

        headerAction(Btn.secondary("Open an account")
                .onClick(e -> ctx.nav().go(AppContext.OPEN_ACCOUNT)));
        headerAction(Btn.primary("New transaction")
                .onClick(e -> ctx.nav().go(AppContext.TRANSACT)));

        JPanel tiles = new JPanel(new GridLayout(1, 4, Theme.SPACE_4, 0));
        tiles.setOpaque(false);
        tiles.setAlignmentX(LEFT_ALIGNMENT);
        tiles.add(heldTile);
        tiles.add(accountsTile);
        tiles.add(inTile);
        tiles.add(outTile);
        tiles.setMaximumSize(new Dimension(Integer.MAX_VALUE, 156));

        recent.setOpaque(false);
        recent.setLayout(new BoxLayout(recent, BoxLayout.Y_AXIS));

        Card activity = new Card();
        activity.setLayout(new BorderLayout());
        activity.pad(Theme.SPACE_5, Theme.SPACE_5, Theme.SPACE_4, Theme.SPACE_5);

        JPanel activityHeader = new JPanel(new BorderLayout());
        activityHeader.setOpaque(false);
        activityHeader.add(heading("Recent activity"), BorderLayout.WEST);
        activityHeader.add(Btn.ghost("View all").compact()
                .onClick(e -> ctx.nav().go(AppContext.HISTORY)), BorderLayout.EAST);
        activityHeader.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, Theme.SPACE_3, 0));

        activity.add(activityHeader, BorderLayout.NORTH);
        activity.add(recent, BorderLayout.CENTER);
        activity.setAlignmentX(LEFT_ALIGNMENT);

        JPanel content = column();
        content.add(tiles);
        content.add(Box.createVerticalStrut(Theme.SPACE_4));
        content.add(activity);
        content.add(Box.createVerticalGlue());

        setBody(scrollable(content));
    }

    @Override
    public String id() {
        return AppContext.DASHBOARD;
    }

    @Override
    public void onShow() {
        BankService.Snapshot snapshot = ctx.bank().snapshot();
        heldTile.value(snapshot.totalHeld().withSymbol())
                .note("across every open account");
        accountsTile.value(Integer.toString(snapshot.activeAccounts()))
                .note(snapshot.closedAccounts() + " closed");
        // Zero is not good news or bad news; colouring it reads as if something happened.
        inTile.value(snapshot.creditedToday().withSymbol(),
                     snapshot.creditedToday().isPositive() ? Theme.POSITIVE : Theme.INK_FAINT)
              .note("deposits, transfers in, interest");
        outTile.value(snapshot.debitedToday().withSymbol(),
                      snapshot.debitedToday().isPositive() ? Theme.NEGATIVE : Theme.INK_FAINT)
               .note("withdrawals and transfers out");

        // Short on purpose: this sits to the left of the header buttons in a BorderLayout,
        // and a long line (the data path used to be here) pushes straight under them.
        setSubtitle("Signed in as " + ctx.user().username()
                + "  ·  " + snapshot.ledgerEntries() + " ledger entries");

        recent.removeAll();
        List<Transaction> history = ctx.bank().history();
        if (history.isEmpty()) {
            recent.add(emptyState());
        } else {
            List<Transaction> newest = history.subList(0, Math.min(RECENT_ROWS, history.size()));
            for (int i = 0; i < newest.size(); i++) {
                recent.add(row(newest.get(i), i < newest.size() - 1));
            }
        }
        recent.revalidate();
        recent.repaint();
    }

    private JPanel emptyState() {
        JPanel empty = new JPanel();
        empty.setOpaque(false);
        empty.setLayout(new BoxLayout(empty, BoxLayout.Y_AXIS));
        empty.setBorder(javax.swing.BorderFactory.createEmptyBorder(
                Theme.SPACE_6, 0, Theme.SPACE_6, 0));

        JLabel headline = new JLabel("Nothing has happened yet");
        headline.setFont(Theme.H2);
        headline.setForeground(Theme.INK);
        headline.setAlignmentX(CENTER_ALIGNMENT);

        JLabel hint = caption("Open an account to start recording transactions — "
                + "or load a sample branch to see the terminal with data in it.");
        hint.setAlignmentX(CENTER_ALIGNMENT);
        hint.setBorder(javax.swing.BorderFactory.createEmptyBorder(Theme.SPACE_2, 0, Theme.SPACE_4, 0));

        Btn open = Btn.primary("Open an account")
                .onClick(e -> ctx.nav().go(AppContext.OPEN_ACCOUNT));
        Btn sample = Btn.secondary("Load sample accounts").onClick(e -> loadSample());

        JPanel buttons = new JPanel();
        buttons.setOpaque(false);
        buttons.setLayout(new javax.swing.BoxLayout(buttons, javax.swing.BoxLayout.X_AXIS));
        buttons.setAlignmentX(CENTER_ALIGNMENT);
        buttons.add(open);
        buttons.add(Box.createHorizontalStrut(Theme.SPACE_2));
        buttons.add(sample);
        buttons.setMaximumSize(new Dimension(460, 48));

        empty.add(headline);
        empty.add(hint);
        empty.add(buttons);
        return empty;
    }

    /**
     * Fills an empty bank with a demonstration branch. Offered only while there are no
     * accounts, so it can never be confused with, or mixed into, real records.
     */
    private void loadSample() {
        attempt(() -> {
            int created = com.delta.bank.service.DemoData.seed(ctx.bank());
            if (created == 0) {
                banner.info("The bank already holds accounts, so nothing was added.");
                return;
            }
            onShow();
            banner.success("Loaded a sample branch: " + created + " accounts with about four "
                    + "months of activity. Everything here can be edited, closed or deleted "
                    + "from the data folder like any other record.");
        });
    }

    /** One line of the activity feed. */
    private JPanel row(Transaction transaction, boolean withRule) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setBorder(javax.swing.BorderFactory.createCompoundBorder(
                withRule ? javax.swing.BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER)
                         : javax.swing.BorderFactory.createEmptyBorder(),
                javax.swing.BorderFactory.createEmptyBorder(11, 0, 11, 0)));

        String holder = ctx.bank().findAccount(transaction.accountNumber())
                .map(Account::holderName)
                .orElse("Account " + transaction.accountNumber());

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        JLabel title = new JLabel(transaction.type().label() + "  ·  " + holder);
        title.setFont(Theme.BODY_STRONG);
        title.setForeground(Theme.INK);
        title.setAlignmentX(LEFT_ALIGNMENT);
        JLabel meta = caption(transaction.at().format(WHEN)
                + "  ·  " + transaction.accountNumber()
                + "  ·  " + transaction.description());
        left.add(title);
        left.add(Box.createVerticalStrut(3));
        left.add(meta);

        boolean credit = transaction.type().isCredit();
        JLabel amount = new JLabel((credit ? "+" : "-") + transaction.amount().withSymbol());
        amount.setFont(Theme.NUMERIC_STRONG);
        amount.setForeground(credit ? Theme.POSITIVE : Theme.NEGATIVE);

        JLabel after = new JLabel(transaction.balanceAfter().withSymbol());
        after.setFont(Theme.SMALL);
        after.setForeground(Theme.INK_FAINT);
        after.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);

        JPanel right = new JPanel();
        right.setOpaque(false);
        right.setLayout(new BoxLayout(right, BoxLayout.Y_AXIS));
        amount.setAlignmentX(RIGHT_ALIGNMENT);
        after.setAlignmentX(RIGHT_ALIGNMENT);
        right.add(amount);
        right.add(Box.createVerticalStrut(3));
        right.add(after);

        row.add(left, BorderLayout.WEST);
        row.add(right, BorderLayout.EAST);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        return row;
    }
}
