package com.delta.bank.ui.components;

import com.delta.bank.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;

/**
 * An inline status strip shown at the top of a screen.
 *
 * <p>Replaces the pile of {@code JOptionPane.showMessageDialog} calls in the original. A
 * banner does not steal focus, does not have to be dismissed before the next action, and
 * leaves the result of the last operation on screen while the teller carries on.</p>
 */
public final class Banner extends JPanel {

    private static final long serialVersionUID = 1L;

    public enum Kind { SUCCESS, ERROR, INFO }

    private final JLabel label = new JLabel();
    private Kind kind = Kind.INFO;
    private Timer autoHide;

    public Banner() {
        setLayout(new BorderLayout());
        setOpaque(false);
        setVisible(false);
        setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        label.setFont(Theme.BODY);
        add(label, BorderLayout.CENTER);
    }

    public void success(String message) {
        show(Kind.SUCCESS, message, 6000);
    }

    public void error(String message) {
        show(Kind.ERROR, message, 0);
    }

    public void info(String message) {
        show(Kind.INFO, message, 0);
    }

    /** @param holdMillis how long before it fades away; {@code 0} keeps it until replaced */
    public void show(Kind kind, String message, int holdMillis) {
        this.kind = kind;
        label.setText("<html>" + escape(message) + "</html>");
        label.setForeground(switch (kind) {
            case SUCCESS -> Theme.POSITIVE;
            case ERROR -> Theme.NEGATIVE;
            case INFO -> Theme.INK;
        });
        setVisible(true);
        revalidate();
        repaint();

        if (autoHide != null) {
            autoHide.stop();
        }
        if (holdMillis > 0) {
            autoHide = new Timer(holdMillis, e -> clear());
            autoHide.setRepeats(false);
            autoHide.start();
        }
    }

    public void clear() {
        if (autoHide != null) {
            autoHide.stop();
        }
        setVisible(false);
        revalidate();
        java.awt.Container parent = getParent();
        if (parent != null) {
            parent.repaint();
        }
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Theme.prepare(g);
        Color fill = switch (kind) {
            case SUCCESS -> Theme.POSITIVE_SOFT;
            case ERROR -> Theme.NEGATIVE_SOFT;
            case INFO -> Theme.ACCENT_SOFT;
        };
        Color edge = switch (kind) {
            case SUCCESS -> Theme.POSITIVE;
            case ERROR -> Theme.NEGATIVE;
            case INFO -> Theme.ACCENT;
        };
        g2.setColor(fill);
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1,
                Theme.RADIUS_CONTROL, Theme.RADIUS_CONTROL);
        // A 3px bar on the leading edge, so the kind is legible without relying on hue.
        g2.setColor(edge);
        g2.fillRoundRect(0, 0, 6, getHeight() - 1, Theme.RADIUS_CONTROL, Theme.RADIUS_CONTROL);
        g2.fillRect(3, 0, 3, getHeight() - 1);
        g2.dispose();
        super.paintComponent(g);
    }

    private static String escape(String raw) {
        return raw.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
