package com.delta.bank.ui.components;

import com.delta.bank.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.Component;
import java.awt.Dimension;

/**
 * A labelled input with room for an inline error message.
 *
 * <p>The original project reported every problem through a modal {@code JOptionPane}, which
 * meant the message vanished the moment you dismissed it and never pointed at the field that
 * caused it. Here the message sits under the offending input and stays there until it is
 * fixed.</p>
 */
public final class Field extends JPanel {

    private static final long serialVersionUID = 1L;

    private final JLabel caption = new JLabel();
    private final JLabel error = new JLabel();
    private final JComponent input;
    private final String name;

    public Field(String name, String captionText, JComponent input) {
        this.name = name;
        this.input = input;
        setOpaque(false);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setAlignmentX(LEFT_ALIGNMENT);

        caption.setText(captionText);
        caption.setFont(Theme.SMALL_STRONG);
        caption.setForeground(Theme.INK_MUTED);
        caption.setAlignmentX(LEFT_ALIGNMENT);
        caption.setBorder(BorderFactory.createEmptyBorder(0, 2, 6, 0));
        caption.setLabelFor(input);

        input.setAlignmentX(LEFT_ALIGNMENT);

        error.setFont(Theme.SMALL);
        error.setForeground(Theme.NEGATIVE);
        error.setAlignmentX(LEFT_ALIGNMENT);
        error.setBorder(BorderFactory.createEmptyBorder(5, 2, 0, 0));
        error.setVisible(false);

        add(caption);
        add(input);
        add(error);
    }

    public static Field text(String name, String caption) {
        return new Field(name, caption, Inputs.text());
    }

    public static Field text(String name, String caption, String placeholder) {
        return new Field(name, caption, Inputs.text().placeholder(placeholder));
    }

    public static Field secret(String name, String caption) {
        return new Field(name, caption, Inputs.secret());
    }

    public String name() {
        return name;
    }

    /** Re-labels the field; the transact screen swaps "Account number" for "Source account". */
    public void setLabelText(String text) {
        caption.setText(text);
    }

    public JComponent input() {
        return input;
    }

    public Inputs.Text asText() {
        return (Inputs.Text) input;
    }

    public Inputs.Secret asSecret() {
        return (Inputs.Secret) input;
    }

    /**
     * The typed text. Only meaningful for a text field — a password is read through
     * {@link #asSecret()}{@code .getPassword()} so it never becomes a String.
     */
    public String value() {
        return input instanceof Inputs.Text t ? t.getText() : "";
    }

    public void setValue(String value) {
        if (input instanceof javax.swing.text.JTextComponent t) {
            t.setText(value);
        }
    }

    /** Shows a message under the field and outlines it in red. */
    public void showError(String message) {
        error.setText(message);
        error.setVisible(true);
        markInvalid(true);
        revalidate();
        repaint();
    }

    public void clearError() {
        error.setVisible(false);
        markInvalid(false);
        revalidate();
        repaint();
    }

    private void markInvalid(boolean invalid) {
        if (input instanceof Inputs.Text t) {
            t.setInvalid(invalid);
        } else if (input instanceof Inputs.Secret s) {
            s.setInvalid(invalid);
        } else if (input instanceof Select<?> select) {
            select.setInvalid(invalid);
        }
    }

    public void focus() {
        input.requestFocusInWindow();
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }

    /** Lays several fields out in a row with equal widths. */
    public static JPanel row(int gap, Component... fields) {
        JPanel row = new JPanel(new java.awt.GridLayout(1, fields.length, gap, 0));
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);
        for (Component field : fields) {
            row.add(field);
        }
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        return row;
    }
}
