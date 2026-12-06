package com.delta.bank.ui.components;

import com.delta.bank.ui.Theme;

import javax.swing.JPanel;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * A segmented control — a row of mutually exclusive options with a sliding selection.
 *
 * <p>Used instead of three separate Deposit / Withdraw / Transfer windows. The original
 * opened a new {@code JFrame} for each and hid the old one without disposing it, so a busy
 * session accumulated a dozen live frames.</p>
 */
public final class Segmented extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final int HEIGHT = 40;
    private static final int PAD = 4;

    private final List<String> options = new ArrayList<>();
    private int selected;
    private int hovered = -1;
    private IntConsumer onChange = index -> { };

    public Segmented(String... labels) {
        options.addAll(List.of(labels));
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setFocusable(true);

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int index = indexAt(e.getX());
                if (index != hovered) {
                    hovered = index;
                    repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovered = -1;
                repaint();
            }

            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                int index = indexAt(e.getX());
                if (index >= 0) {
                    select(index);
                }
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);

        // Left/right arrows move between segments, as a real tab strip would.
        addKeyListener(new java.awt.event.KeyAdapter() {
            @Override
            public void keyPressed(java.awt.event.KeyEvent e) {
                if (e.getKeyCode() == java.awt.event.KeyEvent.VK_LEFT && selected > 0) {
                    select(selected - 1);
                } else if (e.getKeyCode() == java.awt.event.KeyEvent.VK_RIGHT
                        && selected < options.size() - 1) {
                    select(selected + 1);
                }
            }
        });
        addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent e) {
                repaint();
            }

            @Override
            public void focusLost(java.awt.event.FocusEvent e) {
                repaint();
            }
        });
    }

    public Segmented onChange(IntConsumer listener) {
        this.onChange = listener;
        return this;
    }

    public int selectedIndex() {
        return selected;
    }

    public void select(int index) {
        if (index < 0 || index >= options.size() || index == selected) {
            return;
        }
        selected = index;
        repaint();
        onChange.accept(index);
    }

    private int segmentWidth() {
        return Math.max(1, (getWidth() - 2 * PAD) / Math.max(1, options.size()));
    }

    private int indexAt(int x) {
        int index = (x - PAD) / segmentWidth();
        return index >= 0 && index < options.size() ? index : -1;
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(Theme.BODY_STRONG);
        int widest = 0;
        for (String option : options) {
            widest = Math.max(widest, fm.stringWidth(option));
        }
        return new Dimension((widest + 46) * options.size() + 2 * PAD, HEIGHT);
    }

    @Override
    public Dimension getMaximumSize() {
        return getPreferredSize();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Theme.prepare(g);
        int w = getWidth();
        int h = getHeight();

        g2.setColor(Theme.SURFACE_SUNKEN);
        g2.fillRoundRect(0, 0, w - 1, h - 1, 11, 11);

        int segment = segmentWidth();
        if (hovered >= 0 && hovered != selected) {
            g2.setColor(Theme.alpha(Theme.INK, 12));
            g2.fillRoundRect(PAD + hovered * segment, PAD, segment, h - 2 * PAD, 8, 8);
        }

        g2.setColor(Theme.SURFACE);
        g2.fillRoundRect(PAD + selected * segment, PAD, segment, h - 2 * PAD, 8, 8);
        g2.setColor(Theme.BORDER_STRONG);
        g2.drawRoundRect(PAD + selected * segment, PAD, segment - 1, h - 2 * PAD - 1, 8, 8);

        if (isFocusOwner()) {
            g2.setStroke(new java.awt.BasicStroke(2f));
            g2.setColor(Theme.ACCENT_RING);
            g2.drawRoundRect(PAD + selected * segment - 1, PAD - 1,
                    segment + 1, h - 2 * PAD + 1, 9, 9);
        }

        Font font = Theme.BODY_STRONG;
        g2.setFont(font);
        FontMetrics fm = g2.getFontMetrics();
        for (int i = 0; i < options.size(); i++) {
            String label = options.get(i);
            int x = PAD + i * segment + (segment - fm.stringWidth(label)) / 2;
            int y = (h + fm.getAscent() - fm.getDescent()) / 2;
            g2.setColor(i == selected ? Theme.INK : Theme.INK_MUTED);
            g2.drawString(label, x, y);
        }
        g2.dispose();
    }
}
