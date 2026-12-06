package com.delta.bank.ui.components;

import com.delta.bank.model.AccountStatus;
import com.delta.bank.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;

/** A small status chip: {@code Active}, {@code Frozen}, {@code Closed}. */
public final class Pill extends JLabel {

    private static final long serialVersionUID = 1L;

    private Color fill;
    private Color ink;

    public Pill(String text, Color fill, Color ink) {
        super(text);
        this.fill = fill;
        this.ink = ink;
        setFont(Theme.SMALL_STRONG);
        setForeground(ink);
        setOpaque(false);
        setHorizontalAlignment(CENTER);
        setBorder(BorderFactory.createEmptyBorder(4, 11, 4, 11));
    }

    public static Pill forStatus(AccountStatus status) {
        return switch (status) {
            case ACTIVE -> new Pill("Active", Theme.POSITIVE_SOFT, Theme.POSITIVE);
            case FROZEN -> new Pill("Frozen", Theme.WARNING_SOFT, Theme.WARNING);
            case CLOSED -> new Pill("Closed", Theme.SURFACE_SUNKEN, Theme.INK_MUTED);
        };
    }

    public void set(String text, Color fill, Color ink) {
        setText(text);
        this.fill = fill;
        this.ink = ink;
        setForeground(ink);
        repaint();
    }

    @Override
    public Dimension getMaximumSize() {
        return getPreferredSize();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Theme.prepare(g);
        g2.setColor(fill);
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
        g2.dispose();
        super.paintComponent(g);
    }
}
