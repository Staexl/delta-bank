package com.delta.bank.ui.components;

import com.delta.bank.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;

/** A rounded surface with a hairline border and a soft drop shadow. */
public class Card extends JPanel {

    private static final long serialVersionUID = 1L;

    /** How far the shadow spreads; the border is inset by this much on every side. */
    private static final int SHADOW = 6;

    private final int radius;
    private Color fill = Theme.SURFACE;
    private Color outline = Theme.BORDER;
    private boolean shadow = true;

    public Card() {
        this(Theme.RADIUS_CARD);
    }

    public Card(int radius) {
        this.radius = radius;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(
                Theme.SPACE_5, Theme.SPACE_5, Theme.SPACE_5, Theme.SPACE_5));
    }

    public Card(LayoutManager layout) {
        this();
        setLayout(layout);
    }

    public Card fill(Color color) {
        this.fill = color;
        repaint();
        return this;
    }

    public Card outline(Color color) {
        this.outline = color;
        repaint();
        return this;
    }

    public Card flat() {
        this.shadow = false;
        repaint();
        return this;
    }

    public Card pad(int top, int left, int bottom, int right) {
        setBorder(BorderFactory.createEmptyBorder(top, left, bottom, right));
        return this;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Theme.prepare(g);
        int w = getWidth();
        int h = getHeight();
        int inset = shadow ? SHADOW : 0;

        if (shadow) {
            // Three stacked translucent rectangles read as a soft shadow without the cost
            // of a real blur, and stay crisp at any HiDPI scale factor.
            for (int i = SHADOW; i >= 1; i--) {
                g2.setColor(Theme.alpha(new Color(0x1B2B4B), 3 + (SHADOW - i)));
                g2.fillRoundRect(inset - i, inset - i + 2,
                        w - 2 * inset + 2 * i, h - 2 * inset + 2 * i - 2,
                        radius + i, radius + i);
            }
        }

        g2.setColor(fill);
        g2.fillRoundRect(inset, inset, w - 2 * inset - 1, h - 2 * inset - 1, radius, radius);
        if (outline != null) {
            g2.setColor(outline);
            g2.drawRoundRect(inset, inset, w - 2 * inset - 1, h - 2 * inset - 1, radius, radius);
        }
        g2.dispose();
        super.paintComponent(g);
    }
}
