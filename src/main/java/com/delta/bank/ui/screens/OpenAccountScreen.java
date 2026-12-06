package com.delta.bank.ui.screens;

import com.delta.bank.model.Account;
import com.delta.bank.model.AccountType;
import com.delta.bank.model.Money;
import com.delta.bank.service.BankException;
import com.delta.bank.ui.AppContext;
import com.delta.bank.ui.Theme;
import com.delta.bank.ui.components.Btn;
import com.delta.bank.ui.components.Card;
import com.delta.bank.ui.components.Field;
import com.delta.bank.ui.components.Select;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.Dimension;
import java.util.List;

/** The "open an account" form. */
public final class OpenAccountScreen extends Screen {

    private static final long serialVersionUID = 1L;

    private final Field name = Field.text("name", "Account holder", "e.g. Omar El Atty");
    private final Field email = Field.text("email", "Email", "name@example.com");
    private final Field phone = Field.text("phone", "Phone", "+20 100 123 4567");
    private final Field typeField = new Field("type", "Account type", new Select<>(AccountType.values()));
    private final Field opening = Field.text("opening", "Opening deposit", "0.00");
    private final JLabel typeNote = new JLabel();

    private final List<Field> fields;

    public OpenAccountScreen(AppContext ctx) {
        super(ctx, "Open an account", "Details are checked before anything is written.");

        fields = List.of(name, email, phone, typeField, opening);

        headerAction(Btn.secondary("Back to accounts")
                .onClick(e -> ctx.nav().go(AppContext.ACCOUNTS)));

        Select<AccountType> typeSelect = typeSelect();
        typeSelect.addActionListener(e -> describeType());

        typeNote.setFont(Theme.SMALL);
        typeNote.setForeground(Theme.INK_MUTED);
        typeNote.setAlignmentX(LEFT_ALIGNMENT);
        typeNote.setBorder(BorderFactory.createEmptyBorder(Theme.SPACE_2, 2, 0, 0));

        Btn submit = Btn.primary("Open account").wide().onClick(e -> submit());
        Btn reset = Btn.secondary("Clear").onClick(e -> clearForm());

        JPanel buttons = new JPanel();
        buttons.setOpaque(false);
        buttons.setLayout(new BoxLayout(buttons, BoxLayout.X_AXIS));
        buttons.setAlignmentX(LEFT_ALIGNMENT);
        buttons.add(submit);
        buttons.add(Box.createHorizontalStrut(Theme.SPACE_2));
        buttons.add(reset);
        buttons.add(Box.createHorizontalGlue());
        buttons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));

        Card form = new Card();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.pad(Theme.SPACE_5, Theme.SPACE_5, Theme.SPACE_5, Theme.SPACE_5);
        form.setAlignmentX(LEFT_ALIGNMENT);
        form.setMaximumSize(new Dimension(760, Integer.MAX_VALUE));

        form.add(heading("Customer"));
        form.add(Box.createVerticalStrut(Theme.SPACE_4));
        form.add(name);
        form.add(Box.createVerticalStrut(Theme.SPACE_4));
        form.add(Field.row(Theme.SPACE_4, email, phone));
        form.add(Box.createVerticalStrut(Theme.SPACE_5));
        form.add(new javax.swing.JSeparator());
        form.add(Box.createVerticalStrut(Theme.SPACE_5));
        form.add(heading("Account"));
        form.add(Box.createVerticalStrut(Theme.SPACE_4));
        form.add(Field.row(Theme.SPACE_4, typeField, opening));
        form.add(typeNote);
        form.add(Box.createVerticalStrut(Theme.SPACE_5));
        form.add(buttons);

        JPanel content = column();
        content.add(form);
        content.add(Box.createVerticalGlue());
        setBody(scrollable(content));

        describeType();
    }

    private Select<AccountType> typeSelect() {
        @SuppressWarnings("unchecked")
        Select<AccountType> select = (Select<AccountType>) typeField.input();
        return select;
    }

    @Override
    public String id() {
        return AppContext.OPEN_ACCOUNT;
    }

    @Override
    public void onShow() {
        banner.clear();
        fields.forEach(Field::clearError);
        name.focus();
    }

    /** Explains what the chosen type implies, before the customer is committed to it. */
    private void describeType() {
        AccountType chosen = typeSelect().value();
        if (chosen == null) {
            return;
        }
        String rate = chosen.annualInterestRate()
                .multiply(java.math.BigDecimal.valueOf(100))
                .stripTrailingZeros().toPlainString();
        typeNote.setText(chosen.earnsInterest()
                ? chosen.label() + " earns " + rate + "% a year, posted monthly, and must keep "
                  + chosen.minimumBalance().withSymbol() + " in the account."
                : chosen.label() + " earns no interest and has no minimum balance.");
    }

    private void clearForm() {
        fields.forEach(Field::clearError);
        name.setValue("");
        email.setValue("");
        phone.setValue("");
        opening.setValue("");
        typeSelect().setSelectedIndex(0);
        banner.clear();
        name.focus();
    }

    private void submit() {
        fields.forEach(Field::clearError);
        banner.clear();
        try {
            String rawOpening = opening.value().trim();
            Money deposit = rawOpening.isEmpty() ? Money.ZERO : Money.parse(rawOpening);
            Account created = ctx.bank().openAccount(
                    name.value(), email.value(), phone.value(), typeSelect().value(), deposit);

            banner.success("Account " + created.formattedNumber() + " opened for "
                    + created.holderName() + " with an opening balance of "
                    + created.balance().withSymbol() + ".");
            clearFormKeepingBanner();
        } catch (NumberFormatException e) {
            opening.showError("Enter the amount as a number, for example 250.00");
            opening.focus();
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

    private void clearFormKeepingBanner() {
        name.setValue("");
        email.setValue("");
        phone.setValue("");
        opening.setValue("");
        typeSelect().setSelectedIndex(0);
        name.focus();
    }
}
