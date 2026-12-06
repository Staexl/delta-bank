package com.delta.bank.ui.screens;

import com.delta.bank.model.Account;
import com.delta.bank.service.BankException;
import com.delta.bank.store.DataStoreException;
import com.delta.bank.ui.AppContext;
import com.delta.bank.ui.Theme;
import com.delta.bank.ui.components.Banner;
import com.delta.bank.ui.components.Btn;
import com.delta.bank.ui.components.Field;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import java.awt.Dimension;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.List;

/**
 * Edits the contact details on an existing account.
 *
 * <p>The original "Modify account" screen constructed a brand-new {@code pacc}, set the three
 * typed values on it, printed them back to a label and discarded it — so it never modified
 * anything, and it consumed an account number from the counter every time it ran.</p>
 */
public final class EditAccountDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private final AppContext ctx;
    private final Account account;
    private final Banner banner = new Banner();

    private final Field name = Field.text("name", "Account holder");
    private final Field email = Field.text("email", "Email");
    private final Field phone = Field.text("phone", "Phone");
    private final List<Field> fields = List.of(name, email, phone);

    private boolean saved;

    public EditAccountDialog(Window owner, AppContext ctx, Account account) {
        super(owner, "Edit account " + account.number(), ModalityType.APPLICATION_MODAL);
        this.ctx = ctx;
        this.account = account;
        setResizable(false);

        name.setValue(account.holderName());
        email.setValue(account.email());
        phone.setValue(account.phone());

        JLabel headline = new JLabel("Edit account details");
        headline.setFont(Theme.H1);
        headline.setForeground(Theme.INK);
        headline.setAlignmentX(LEFT_ALIGNMENT);

        JLabel meta = new JLabel(account.formattedNumber() + "  ·  " + account.type().label()
                + "  ·  opened " + account.openedOn());
        meta.setFont(Theme.SMALL);
        meta.setForeground(Theme.INK_FAINT);
        meta.setAlignmentX(LEFT_ALIGNMENT);
        meta.setBorder(BorderFactory.createEmptyBorder(6, 0, Theme.SPACE_5, 0));

        Btn cancel = Btn.secondary("Cancel").onClick(e -> dispose());
        Btn save = Btn.primary("Save changes").onClick(e -> save());

        JPanel buttons = new JPanel();
        buttons.setOpaque(false);
        buttons.setLayout(new BoxLayout(buttons, BoxLayout.X_AXIS));
        buttons.setAlignmentX(LEFT_ALIGNMENT);
        buttons.add(Box.createHorizontalGlue());
        buttons.add(cancel);
        buttons.add(Box.createHorizontalStrut(Theme.SPACE_2));
        buttons.add(save);
        buttons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));

        JPanel content = new JPanel();
        content.setBackground(Theme.SURFACE);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(
                Theme.SPACE_5, Theme.SPACE_5, Theme.SPACE_5, Theme.SPACE_5));
        content.setPreferredSize(new Dimension(440, 430));

        banner.setAlignmentX(LEFT_ALIGNMENT);
        content.add(headline);
        content.add(meta);
        content.add(banner);
        content.add(Box.createVerticalStrut(Theme.SPACE_2));
        content.add(name);
        content.add(Box.createVerticalStrut(Theme.SPACE_4));
        content.add(email);
        content.add(Box.createVerticalStrut(Theme.SPACE_4));
        content.add(phone);
        content.add(Box.createVerticalGlue());
        content.add(buttons);
        setContentPane(content);

        getRootPane().setDefaultButton(save);
        content.getInputMap(JPanel.WHEN_IN_FOCUSED_WINDOW)
               .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "cancel");
        content.getActionMap().put("cancel", new javax.swing.AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent e) {
                dispose();
            }
        });

        pack();
        setLocationRelativeTo(owner);
        javax.swing.SwingUtilities.invokeLater(name::focus);
    }

    public boolean wasSaved() {
        return saved;
    }

    private void save() {
        fields.forEach(Field::clearError);
        banner.clear();
        try {
            ctx.bank().updateContactDetails(account.number(),
                    name.value(), email.value(), phone.value());
            saved = true;
            dispose();
        } catch (BankException e) {
            fields.stream()
                  .filter(f -> f.name().equals(e.field()))
                  .findFirst()
                  .ifPresentOrElse(f -> {
                      f.showError(e.getMessage());
                      f.focus();
                  }, () -> banner.error(e.getMessage()));
        } catch (DataStoreException e) {
            banner.error("The change could not be saved: " + e.getMessage());
        }
    }
}
