package com.delta.bank.ui.components;

import com.delta.bank.ui.Theme;

import javax.swing.JLabel;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Insets;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

/**
 * Body text that re-wraps to whatever width it is given.
 *
 * <p>A plain {@code JLabel} with HTML needs its wrap width baked into the markup, which is
 * fine until the container is resized or reused at another width — then the text is clipped
 * at the column edge with words missing. This re-emits the markup on every resize.</p>
 */
public final class Paragraph extends JLabel {

    private static final long serialVersionUID = 1L;

    private final String source;
    private int lastWidth = -1;

    public Paragraph(String html) {
        this.source = html;
        setFont(Theme.BODY);
        setForeground(Theme.INK_MUTED);
        setAlignmentX(LEFT_ALIGNMENT);
        setVerticalAlignment(TOP);
        setText(Theme.wrapped(html, 320));

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                reflow();
            }
        });
    }

    public Paragraph font(Font font) {
        setFont(font);
        lastWidth = -1;
        reflow();
        return this;
    }

    public Paragraph colour(java.awt.Color colour) {
        setForeground(colour);
        return this;
    }

    /** Lets a {@code BoxLayout} stretch this to the container width. */
    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, super.getMaximumSize().height);
    }

    private void reflow() {
        Insets insets = getInsets();
        int available = getWidth() - insets.left - insets.right;
        // The guard is what stops setText -> revalidate -> resize -> setText looping.
        if (available < 60 || available == lastWidth) {
            return;
        }
        lastWidth = available;
        setText(Theme.wrapped(source, available));
        revalidate();
    }
}
