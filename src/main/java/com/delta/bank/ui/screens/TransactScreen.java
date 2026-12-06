package com.delta.bank.ui.screens;

import com.delta.bank.model.Account;
import com.delta.bank.model.Money;
import com.delta.bank.model.Transaction;
import com.delta.bank.service.BankException;
import com.delta.bank.service.Validators;
import com.delta.bank.ui.AppContext;
import com.delta.bank.ui.Theme;
import com.delta.bank.ui.components.Btn;
import com.delta.bank.ui.components.Card;
import com.delta.bank.ui.components.Field;
import com.delta.bank.ui.components.Pill;
import com.delta.bank.ui.components.Segmented;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.List;
import java.util.Optional;

/**
 * Deposit, withdraw and transfer, on one screen.
 *
 * <p>These were three separate frames in the original and all three action buttons were
 * empty. The panel on the right previews the account as you type its number, so the teller
 * can see whose account it is and what the balance will be before committing.</p>
 */
public final class TransactScreen extends Screen {

    private static final long serialVersionUID = 1L;

    private static final int DEPOSIT = 0;
    private static final int WITHDRAW = 1;
    private static final int TRANSFER = 2;

    private final Segmented mode = new Segmented("Deposit", "Withdraw", "Transfer");

    private final Field account = Field.text("account", "Account number", "1000000001");
    private final Field target = Field.text("to", "Destination account", "1000000002");
    private final Field amount = Field.text("amount", "Amount", "0.00");
    private final Field note = Field.text("note", "Description (optional)", "Counter deposit");
    private final List<Field> fields = List.of(account, target, amount, note);

    private final Btn submit = Btn.primary("Deposit").wide();

    private final JPanel preview = new JPanel();
    private final JLabel previewName = new JLabel();
    private final JLabel previewMeta = new JLabel();
    private final JLabel previewBalance = new JLabel();
    private final JLabel previewAfter = new JLabel();
    private final JLabel previewEmpty = new JLabel();
    private final Pill previewStatus = new Pill("", Theme.SURFACE_SUNKEN, Theme.INK_MUTED);

    public TransactScreen(AppContext ctx) {
        super(ctx, "Transactions", "Money moves only when every rule passes.");

        mode.onChange(index -> applyMode());
        mode.setAlignmentX(LEFT_ALIGNMENT);

        DocumentListener livePreview = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { refreshPreview(); }
            @Override public void removeUpdate(DocumentEvent e) { refreshPreview(); }
            @Override public void changedUpdate(DocumentEvent e) { refreshPreview(); }
        };
        account.asText().getDocument().addDocumentListener(livePreview);
        amount.asText().getDocument().addDocumentListener(livePreview);

        submit.onClick(e -> submit());

        Card form = new Card();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.pad(Theme.SPACE_5, Theme.SPACE_5, Theme.SPACE_5, Theme.SPACE_5);
        form.add(mode);
        form.add(Box.createVerticalStrut(Theme.SPACE_5));
        form.add(account);
        form.add(Box.createVerticalStrut(Theme.SPACE_4));
        form.add(target);
        form.add(Box.createVerticalStrut(Theme.SPACE_4));
        form.add(amount);
        form.add(Box.createVerticalStrut(Theme.SPACE_4));
        form.add(note);
        form.add(Box.createVerticalStrut(Theme.SPACE_5));

        JPanel actions = new JPanel();
        actions.setOpaque(false);
        actions.setLayout(new BoxLayout(actions, BoxLayout.X_AXIS));
        actions.setAlignmentX(LEFT_ALIGNMENT);
        actions.add(submit);
        actions.add(Box.createHorizontalGlue());
        actions.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        form.add(actions);
        form.add(Box.createVerticalGlue());

        buildPreview();

        JPanel split = new JPanel(new BorderLayout(Theme.SPACE_4, 0));
        split.setOpaque(false);
        JPanel left = new JPanel(new BorderLayout());
        left.setOpaque(false);
        left.setPreferredSize(new Dimension(480, 10));
        left.add(form, BorderLayout.NORTH);
        split.add(left, BorderLayout.WEST);
        split.add(preview, BorderLayout.CENTER);

        setBody(split);
        applyMode();
    }

    @Override
    public String id() {
        return AppContext.TRANSACT;
    }

    @Override
    public void onShow() {
        fields.forEach(Field::clearError);
        refreshPreview();
        account.focus();
    }

    /** Opens the screen with an account already filled in, from the accounts register. */
    public void prefill(long accountNumber) {
        account.setValue(Long.toString(accountNumber));
        refreshPreview();
        amount.focus();
    }

    private void applyMode() {
        boolean transfer = mode.selectedIndex() == TRANSFER;
        target.setVisible(transfer);
        account.clearError();
        target.clearError();
        amount.clearError();
        banner.clear();

        switch (mode.selectedIndex()) {
            case DEPOSIT -> {
                submit.setText("Deposit");
                account.setLabelText("Account number");
            }
            case WITHDRAW -> {
                submit.setText("Withdraw");
                account.setLabelText("Account number");
            }
            default -> {
                submit.setText("Transfer");
                account.setLabelText("Source account");
            }
        }
        refreshPreview();
        revalidate();
        repaint();
    }

    // ------------------------------------------------------------------ preview

    private void buildPreview() {
        Card card = new Card();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.pad(Theme.SPACE_5, Theme.SPACE_5, Theme.SPACE_5, Theme.SPACE_5);

        JLabel title = new JLabel("SELECTED ACCOUNT");
        title.setFont(Theme.SMALL_STRONG);
        title.setForeground(Theme.INK_FAINT);
        title.setAlignmentX(LEFT_ALIGNMENT);

        previewName.setFont(Theme.H1);
        previewName.setForeground(Theme.INK);
        previewName.setAlignmentX(LEFT_ALIGNMENT);
        previewName.setBorder(BorderFactory.createEmptyBorder(Theme.SPACE_3, 0, 0, 0));

        previewMeta.setFont(Theme.SMALL);
        previewMeta.setForeground(Theme.INK_MUTED);
        previewMeta.setAlignmentX(LEFT_ALIGNMENT);
        previewMeta.setBorder(BorderFactory.createEmptyBorder(6, 0, Theme.SPACE_3, 0));

        previewStatus.setAlignmentX(LEFT_ALIGNMENT);

        previewBalance.setFont(Theme.NUMERIC_LARGE);
        previewBalance.setForeground(Theme.INK);
        previewBalance.setAlignmentX(LEFT_ALIGNMENT);
        previewBalance.setBorder(BorderFactory.createEmptyBorder(Theme.SPACE_5, 0, 0, 0));

        previewAfter.setFont(Theme.BODY);
        previewAfter.setForeground(Theme.INK_MUTED);
        previewAfter.setAlignmentX(LEFT_ALIGNMENT);
        previewAfter.setBorder(BorderFactory.createEmptyBorder(Theme.SPACE_2, 0, 0, 0));

        previewEmpty.setFont(Theme.BODY);
        previewEmpty.setForeground(Theme.INK_FAINT);
        previewEmpty.setAlignmentX(LEFT_ALIGNMENT);
        previewEmpty.setText("Type an account number to see the account here.");
        previewEmpty.setBorder(BorderFactory.createEmptyBorder(Theme.SPACE_4, 0, 0, 0));

        card.add(title);
        card.add(previewEmpty);
        card.add(previewName);
        card.add(previewMeta);
        card.add(previewStatus);
        card.add(previewBalance);
        card.add(previewAfter);
        card.add(Box.createVerticalGlue());

        preview.setOpaque(false);
        preview.setLayout(new BorderLayout());
        preview.add(card, BorderLayout.NORTH);
    }

    private void refreshPreview() {
        Optional<Account> found = lookup(account.value());
        boolean present = found.isPresent();
        previewEmpty.setVisible(!present);
        previewName.setVisible(present);
        previewMeta.setVisible(present);
        previewStatus.setVisible(present);
        previewBalance.setVisible(present);
        previewAfter.setVisible(present);

        if (!present) {
            preview.revalidate();
            preview.repaint();
            return;
        }

        Account a = found.get();
        previewName.setText(a.holderName());
        previewMeta.setText(a.formattedNumber() + "  ·  " + a.type().label()
                + "  ·  " + a.email());
        previewStatus.set(a.status().label(),
                switch (a.status()) {
                    case ACTIVE -> Theme.POSITIVE_SOFT;
                    case FROZEN -> Theme.WARNING_SOFT;
                    case CLOSED -> Theme.SURFACE_SUNKEN;
                },
                switch (a.status()) {
                    case ACTIVE -> Theme.POSITIVE;
                    case FROZEN -> Theme.WARNING;
                    case CLOSED -> Theme.INK_MUTED;
                });
        previewBalance.setText(a.balance().withSymbol());

        String projection = projectedBalance(a);
        previewAfter.setText(projection);
        preview.revalidate();
        preview.repaint();
    }

    /** Shows what the balance would become, so a shortfall is visible before submitting. */
    private String projectedBalance(Account a) {
        String raw = amount.value().trim();
        if (raw.isEmpty()) {
            if (a.type().minimumBalance().isPositive()) {
                return "Available to withdraw: " + a.availableToWithdraw().withSymbol();
            }
            return " ";
        }
        Money value;
        try {
            value = Money.parse(raw);
        } catch (NumberFormatException e) {
            return " ";
        }
        if (!value.isPositive()) {
            return " ";
        }
        if (mode.selectedIndex() == DEPOSIT) {
            return "After this deposit: " + a.balance().plus(value).withSymbol();
        }
        Money available = a.availableToWithdraw();
        if (value.greaterThan(available)) {
            return "Not enough: only " + available.withSymbol() + " is available.";
        }
        return "After this " + (mode.selectedIndex() == WITHDRAW ? "withdrawal" : "transfer")
                + ": " + a.balance().minus(value).withSymbol();
    }

    private Optional<Account> lookup(String raw) {
        String digits = raw == null ? "" : raw.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) {
            return Optional.empty();
        }
        try {
            return ctx.bank().findAccount(Long.parseLong(digits));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    // ------------------------------------------------------------------- submit

    private void submit() {
        fields.forEach(Field::clearError);
        banner.clear();
        try {
            long from = Validators.requireAccountNumber(account.value(), "account");
            Money value = Validators.requireAmount(amount.value(), "amount");
            String description = note.value();

            switch (mode.selectedIndex()) {
                case DEPOSIT -> {
                    Transaction t = ctx.bank().deposit(from, value, description);
                    banner.success("Deposited " + value.withSymbol() + " into " + from
                            + ". New balance " + t.balanceAfter().withSymbol() + ".");
                }
                case WITHDRAW -> {
                    Transaction t = ctx.bank().withdraw(from, value, description);
                    banner.success("Withdrew " + value.withSymbol() + " from " + from
                            + ". New balance " + t.balanceAfter().withSymbol() + ".");
                }
                default -> {
                    long to = Validators.requireAccountNumber(target.value(), "to");
                    List<Transaction> pair = ctx.bank().transfer(from, to, value, description);
                    banner.success("Transferred " + value.withSymbol() + " from " + from
                            + " to " + to + ". Source balance now "
                            + pair.get(0).balanceAfter().withSymbol() + ".");
                }
            }
            amount.setValue("");
            note.setValue("");
            refreshPreview();
            amount.focus();
        } catch (BankException e) {
            fields.stream()
                  .filter(f -> f.name().equals(e.field()))
                  .findFirst()
                  .ifPresentOrElse(f -> {
                      f.showError(e.getMessage());
                      f.focus();
                  }, () -> banner.error(e.getMessage()));
        }
    }
}
