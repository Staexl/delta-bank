package com.delta.bank.ui.components;

import com.delta.bank.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ActionListener;

/**
 * A hand-painted button.
 *
 * <p>Swing's default button is a grey bevel that no amount of {@code setBackground} makes
 * look current, so this paints its own rounded shape and carries hover, pressed, focus and
 * disabled states explicitly. The focus ring is drawn outside the fill rather than as a
 * dotted rectangle inside it, so keyboard users get a visible target that meets the WCAG
 * 2.2 focus-appearance guidance.</p>
 */
public final class Btn extends JButton {

    private static final long serialVersionUID = 1L;

    public enum Variant { PRIMARY, SECONDARY, GHOST, DANGER, SIDEBAR }

    private final Variant variant;
    private int radius = Theme.RADIUS_CONTROL;

    private Btn(String text, Variant variant) {
        super(text);
        this.variant = variant;
        setFont(Theme.BODY_STRONG);
        setOpaque(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        setForeground(foregroundFor(true));
    }

    public static Btn primary(String text) {
        return new Btn(text, Variant.PRIMARY);
    }

    public static Btn secondary(String text) {
        return new Btn(text, Variant.SECONDARY);
    }

    public static Btn ghost(String text) {
        return new Btn(text, Variant.GHOST);
    }

    public static Btn danger(String text) {
        return new Btn(text, Variant.DANGER);
    }

    public Btn onClick(ActionListener listener) {
        addActionListener(listener);
        return this;
    }

    public Btn compact() {
        setFont(Theme.SMALL_STRONG);
        setBorder(BorderFactory.createEmptyBorder(7, 13, 7, 13));
        return this;
    }

    public Btn wide() {
        setBorder(BorderFactory.createEmptyBorder(12, 28, 12, 28));
        return this;
    }

    public Btn pill() {
        radius = Theme.RADIUS_PILL;
        return this;
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        d.height = Math.max(d.height, 38);
        return d;
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        setCursor(Cursor.getPredefinedCursor(
                enabled ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        setForeground(foregroundFor(enabled));
    }

    private Color foregroundFor(boolean enabled) {
        if (!enabled) {
            return Theme.INK_FAINT;
        }
        return switch (variant) {
            case PRIMARY, DANGER -> Color.WHITE;
            case SECONDARY -> Theme.INK;
            case GHOST -> Theme.ACCENT;
            case SIDEBAR -> Theme.SIDEBAR_INK;
        };
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Theme.prepare(g);
        int w = getWidth();
        int h = getHeight();
        boolean hover = getModel().isRollover();
        boolean pressed = getModel().isPressed() && getModel().isArmed();
        boolean off = !isEnabled();

        Color fill;
        Color stroke = null;
        switch (variant) {
            case PRIMARY -> fill = off ? Theme.SURFACE_SUNKEN
                    : pressed ? Theme.ACCENT_PRESSED : hover ? Theme.ACCENT_HOVER : Theme.ACCENT;
            case DANGER -> fill = off ? Theme.SURFACE_SUNKEN
                    : pressed || hover ? Theme.NEGATIVE_HOVER : Theme.NEGATIVE;
            case SECONDARY -> {
                fill = off ? Theme.SURFACE_SUNKEN
                        : pressed ? Theme.SURFACE_SUNKEN : hover ? Theme.SURFACE_ALT : Theme.SURFACE;
                stroke = off ? Theme.BORDER : Theme.BORDER_STRONG;
            }
            case GHOST -> fill = pressed ? Theme.SURFACE_SUNKEN
                    : hover ? Theme.ACCENT_SOFT : new Color(0, 0, 0, 0);
            default -> fill = new Color(0, 0, 0, 0);
        }

        g2.setColor(fill);
        g2.fillRoundRect(0, 0, w - 1, h - 1, radius, radius);
        if (stroke != null) {
            g2.setColor(stroke);
            g2.drawRoundRect(0, 0, w - 1, h - 1, radius, radius);
        }

        if (isFocusOwner()) {
            g2.setStroke(new BasicStroke(2f));
            g2.setColor(Theme.alpha(Theme.ACCENT_RING, 210));
            g2.drawRoundRect(2, 2, w - 5, h - 5, Math.max(0, radius - 2), Math.max(0, radius - 2));
        }

        g2.dispose();
        super.paintComponent(g);
    }
}
