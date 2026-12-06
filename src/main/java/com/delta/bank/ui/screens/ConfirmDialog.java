package com.delta.bank.ui.screens;

import com.delta.bank.ui.Theme;
import com.delta.bank.ui.components.Btn;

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

/**
 * A themed yes/no dialog for the two actions that cannot be undone.
 *
 * <p>Deliberately not a {@code JOptionPane}: the default one is platform-grey, puts the
 * destructive choice first on some systems, and cannot state the consequence in the same
 * breath as the question.</p>
 */
public final class ConfirmDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    private boolean confirmed;

    public ConfirmDialog(Window owner, String question, String detail, String confirmLabel) {
        super(owner, "", ModalityType.APPLICATION_MODAL);
        setUndecorated(false);
        setTitle(question);
        setResizable(false);

        JPanel content = new JPanel();
        content.setBackground(Theme.SURFACE);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(
                Theme.SPACE_5, Theme.SPACE_5, Theme.SPACE_5, Theme.SPACE_5));

        JLabel headline = new JLabel(question);
        headline.setFont(Theme.H1);
        headline.setForeground(Theme.INK);
        headline.setAlignmentX(LEFT_ALIGNMENT);

        JLabel body = new JLabel(Theme.wrapped(detail, 380));
        body.setFont(Theme.BODY);
        body.setForeground(Theme.INK_MUTED);
        body.setAlignmentX(LEFT_ALIGNMENT);
        body.setBorder(BorderFactory.createEmptyBorder(Theme.SPACE_3, 0, Theme.SPACE_5, 0));

        Btn cancel = Btn.secondary("Cancel").onClick(e -> dispose());
        Btn confirm = Btn.danger(confirmLabel).onClick(e -> {
            confirmed = true;
            dispose();
        });

        JPanel buttons = new JPanel();
        buttons.setOpaque(false);
        buttons.setLayout(new BoxLayout(buttons, BoxLayout.X_AXIS));
        buttons.setAlignmentX(LEFT_ALIGNMENT);
        buttons.add(Box.createHorizontalGlue());
        buttons.add(cancel);
        buttons.add(Box.createHorizontalStrut(Theme.SPACE_2));
        buttons.add(confirm);
        buttons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));

        content.add(headline);
        content.add(body);
        content.add(buttons);
        setContentPane(content);

        // Escape cancels; the safe choice keeps the initial focus.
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
        javax.swing.SwingUtilities.invokeLater(cancel::requestFocusInWindow);
    }

    public boolean confirmed() {
        return confirmed;
    }
}
