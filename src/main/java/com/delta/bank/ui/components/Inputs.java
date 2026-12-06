package com.delta.bank.ui.components;

import com.delta.bank.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.text.JTextComponent;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;

/**
 * Rounded text inputs.
 *
 * <p>All three states a field can be in — resting, focused, invalid — are drawn here so they
 * cannot drift apart between screens. Invalid fields get a red outline <em>and</em> a message
 * underneath (see {@link Field}); colour alone would leave a colour-blind user with no signal
 * at all.</p>
 */
public final class Inputs {

    private Inputs() {
    }

    /** Paints the rounded background, border and focus ring behind a text component. */
    static void paintField(JComponent c, Graphics g, boolean invalid) {
        Graphics2D g2 = Theme.prepare(g);
        int w = c.getWidth();
        int h = c.getHeight();
        boolean focused = c.hasFocus();
        boolean off = !c.isEnabled();

        g2.setColor(off ? Theme.SURFACE_SUNKEN : Theme.SURFACE);
        g2.fillRoundRect(0, 0, w - 1, h - 1, Theme.RADIUS_CONTROL, Theme.RADIUS_CONTROL);

        if (focused && !invalid) {
            g2.setColor(Theme.alpha(Theme.ACCENT_RING, 46));
            g2.setStroke(new BasicStroke(4f));
            g2.drawRoundRect(2, 2, w - 5, h - 5, Theme.RADIUS_CONTROL, Theme.RADIUS_CONTROL);
        }

        Color border = invalid ? Theme.NEGATIVE
                : focused ? Theme.ACCENT
                : off ? Theme.BORDER : Theme.BORDER_STRONG;
        g2.setColor(border);
        g2.setStroke(new BasicStroke(focused || invalid ? 1.6f : 1f));
        g2.drawRoundRect(0, 0, w - 1, h - 1, Theme.RADIUS_CONTROL, Theme.RADIUS_CONTROL);
        g2.dispose();
    }

    private static void dress(JTextComponent field) {
        field.setOpaque(false);
        field.setFont(Theme.BODY);
        field.setForeground(Theme.INK);
        field.setCaretColor(Theme.ACCENT);
        field.setSelectionColor(Theme.ACCENT_SOFT);
        field.setSelectedTextColor(Theme.INK);
        field.setBorder(BorderFactory.createEmptyBorder(10, 13, 10, 13));
    }

    public static Text text() {
        return new Text();
    }

    public static Secret secret() {
        return new Secret();
    }

    /** A single-line text input. */
    public static final class Text extends JTextField {

        private static final long serialVersionUID = 1L;
        private boolean invalid;
        private String placeholder = "";

        Text() {
            dress(this);
        }

        public Text placeholder(String hint) {
            this.placeholder = hint == null ? "" : hint;
            return this;
        }

        public String placeholderText() {
            return placeholder;
        }

        public void setInvalid(boolean invalid) {
            this.invalid = invalid;
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            d.height = Math.max(d.height, 40);
            return d;
        }

        @Override
        protected void paintComponent(Graphics g) {
            paintField(this, g, invalid);
            super.paintComponent(g);
            if (!placeholder.isEmpty() && getText().isEmpty() && !hasFocus()) {
                Graphics2D g2 = Theme.prepare(g);
                g2.setColor(Theme.INK_FAINT);
                g2.setFont(getFont());
                java.awt.FontMetrics fm = g2.getFontMetrics();
                g2.drawString(placeholder, 14,
                        (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
                g2.dispose();
            }
        }
    }

    /** A password input. Never expose its contents as a String — use {@code getPassword()}. */
    public static final class Secret extends JPasswordField {

        private static final long serialVersionUID = 1L;
        private boolean invalid;

        Secret() {
            dress(this);
            setEchoChar('•');
        }

        public void setInvalid(boolean invalid) {
            this.invalid = invalid;
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            d.height = Math.max(d.height, 40);
            return d;
        }

        @Override
        protected void paintComponent(Graphics g) {
            paintField(this, g, invalid);
            super.paintComponent(g);
        }
    }
}
