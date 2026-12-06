package com.delta.bank.ui.components;

import com.delta.bank.ui.Theme;

import javax.swing.JComponent;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;

/**
 * The Delta brand mark, drawn as vectors.
 *
 * <p>It started life as the character {@code △}, which rendered as a missing-glyph box on a
 * machine whose UI font has no U+25B3. Anything in the interface that must always appear is
 * drawn rather than typed.</p>
 */
public final class Mark extends JComponent {

    private static final long serialVersionUID = 1L;

    private final int size;
    private final Color colour;

    public Mark(int size, Color colour) {
        this.size = size;
        this.colour = colour;
        setOpaque(false);
        Dimension bounds = new Dimension(size, size);
        setPreferredSize(bounds);
        setMinimumSize(bounds);
        setMaximumSize(bounds);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Theme.prepare(g);
        float stroke = Math.max(2f, size / 9f);
        g2.setStroke(new BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(colour);

        float pad = stroke;
        float w = size - 2 * pad;
        float h = w * 0.88f;
        float top = (size - h) / 2f;

        Path2D outer = new Path2D.Float();
        outer.moveTo(pad + w / 2f, top);
        outer.lineTo(pad + w, top + h);
        outer.lineTo(pad, top + h);
        outer.closePath();
        g2.draw(outer);

        // A short bar across the lower third turns the triangle into a delta rather than a
        // generic warning sign.
        float barY = top + h * 0.66f;
        float barHalf = w * 0.19f;
        g2.draw(new java.awt.geom.Line2D.Float(
                pad + w / 2f - barHalf, barY, pad + w / 2f + barHalf, barY));
        g2.dispose();
    }
}
