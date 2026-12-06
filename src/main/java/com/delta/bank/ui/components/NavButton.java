package com.delta.bank.ui.components;

import com.delta.bank.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import java.awt.BasicStroke;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ActionListener;

/**
 * One item in the sidebar. The active item is marked with both a filled background and a
 * bar on the leading edge, so the current screen is identifiable without relying on colour.
 */
public final class NavButton extends JButton {

    private static final long serialVersionUID = 1L;

    private final String screenId;
    private final Glyph glyph;
    private boolean active;

    /** Small vector marks, drawn rather than shipped as image files. */
    public enum Glyph { HOME, ACCOUNTS, TRANSACT, HISTORY, INTEREST, EXIT }

    public NavButton(String label, String screenId, Glyph glyph) {
        super(label);
        this.screenId = screenId;
        this.glyph = glyph;
        setFont(Theme.BODY_STRONG);
        setForeground(Theme.SIDEBAR_INK_MUTED);
        setHorizontalAlignment(LEFT);
        setOpaque(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(BorderFactory.createEmptyBorder(11, 46, 11, 14));
    }

    public String screenId() {
        return screenId;
    }

    public NavButton onClick(ActionListener listener) {
        addActionListener(listener);
        return this;
    }

    public void setActive(boolean active) {
        this.active = active;
        setForeground(active ? Theme.SIDEBAR_INK : Theme.SIDEBAR_INK_MUTED);
        repaint();
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Theme.prepare(g);
        int w = getWidth();
        int h = getHeight();
        boolean hover = getModel().isRollover();

        if (active) {
            g2.setColor(Theme.SIDEBAR_ACTIVE);
            g2.fillRoundRect(8, 1, w - 16, h - 2, 10, 10);
            g2.setColor(new java.awt.Color(0x6C8CFF));
            g2.fillRoundRect(8, h / 2 - 9, 3, 18, 3, 3);
        } else if (hover) {
            g2.setColor(Theme.SIDEBAR_HOVER);
            g2.fillRoundRect(8, 1, w - 16, h - 2, 10, 10);
        }

        if (isFocusOwner()) {
            g2.setStroke(new BasicStroke(1.6f));
            g2.setColor(new java.awt.Color(0x6C8CFF));
            g2.drawRoundRect(8, 1, w - 17, h - 3, 10, 10);
        }

        g2.setColor(active ? Theme.SIDEBAR_INK : Theme.SIDEBAR_INK_MUTED);
        g2.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        drawGlyph(g2, 24, h / 2);
        g2.dispose();
        super.paintComponent(g);
    }

    /** Each glyph is drawn inside a 16x16 box centred on (cx, cy). */
    private void drawGlyph(Graphics2D g2, int cx, int cy) {
        int r = 7;
        switch (glyph) {
            case HOME -> {
                g2.drawLine(cx - r, cy, cx, cy - r);
                g2.drawLine(cx, cy - r, cx + r, cy);
                g2.drawRect(cx - r + 2, cy, 2 * r - 4, r);
            }
            case ACCOUNTS -> {
                g2.drawRoundRect(cx - r, cy - r + 2, 2 * r, 2 * r - 4, 3, 3);
                g2.drawLine(cx - r, cy - 1, cx + r, cy - 1);
            }
            case TRANSACT -> {
                g2.drawLine(cx - r, cy - 3, cx + r - 3, cy - 3);
                g2.drawLine(cx + r - 6, cy - 6, cx + r - 3, cy - 3);
                g2.drawLine(cx + r, cy + 3, cx - r + 3, cy + 3);
                g2.drawLine(cx - r + 6, cy + 6, cx - r + 3, cy + 3);
            }
            case HISTORY -> {
                g2.drawOval(cx - r, cy - r, 2 * r, 2 * r);
                g2.drawLine(cx, cy - 4, cx, cy);
                g2.drawLine(cx, cy, cx + 4, cy + 1);
            }
            case INTEREST -> {
                g2.drawLine(cx - r, cy + r - 2, cx - 2, cy - 1);
                g2.drawLine(cx - 2, cy - 1, cx + 2, cy + 2);
                g2.drawLine(cx + 2, cy + 2, cx + r, cy - r + 1);
                g2.drawLine(cx + r, cy - r + 1, cx + r - 4, cy - r + 1);
                g2.drawLine(cx + r, cy - r + 1, cx + r, cy - r + 5);
            }
            case EXIT -> {
                g2.drawLine(cx - r + 1, cy - r, cx - r + 1, cy + r);
                g2.drawLine(cx - r + 1, cy - r, cx + 1, cy - r);
                g2.drawLine(cx - r + 1, cy + r, cx + 1, cy + r);
                g2.drawLine(cx - 1, cy, cx + r, cy);
                g2.drawLine(cx + r - 4, cy - 4, cx + r, cy);
                g2.drawLine(cx + r - 4, cy + 4, cx + r, cy);
            }
        }
    }
}
