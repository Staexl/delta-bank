package com.delta.bank.ui.components;

import com.delta.bank.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JList;
import javax.swing.plaf.basic.BasicComboBoxUI;
import java.awt.BasicStroke;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;

/** A drop-down that matches {@link Inputs} rather than the platform's grey one. */
public final class Select<T> extends JComboBox<T> {

    private static final long serialVersionUID = 1L;

    private boolean invalid;

    public Select(T[] items) {
        super(items);
        setOpaque(false);
        setFont(Theme.BODY);
        setForeground(Theme.INK);
        setBackground(Theme.SURFACE);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(BorderFactory.createEmptyBorder(9, 9, 9, 30));
        setFocusable(true);

        setUI(new BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton blank = new JButton();
                blank.setBorder(BorderFactory.createEmptyBorder());
                blank.setContentAreaFilled(false);
                blank.setFocusable(false);
                blank.setPreferredSize(new Dimension(26, 26));
                return blank;
            }
        });

        setRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focused) {
                super.getListCellRendererComponent(list, value, index, selected, focused);
                setFont(Theme.BODY);
                setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
                setBackground(selected ? Theme.ACCENT_SOFT : Theme.SURFACE);
                setForeground(Theme.INK);
                return this;
            }
        });
    }

    public void setInvalid(boolean invalid) {
        this.invalid = invalid;
        repaint();
    }

    @SuppressWarnings("unchecked")
    public T value() {
        return (T) getSelectedItem();
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        d.height = Math.max(d.height, 40);
        return d;
    }

    /**
     * Fills the width it is given inside a {@link Field}, but yields to an explicit
     * {@code setMaximumSize} — without the {@code isMaximumSizeSet} check this override
     * silently won every time, and a toolbar drop-down set to 160px stretched to fill the row.
     */
    @Override
    public Dimension getMaximumSize() {
        return isMaximumSizeSet()
                ? super.getMaximumSize()
                : new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Inputs.paintField(this, g, invalid);
        super.paintComponent(g);

        Graphics2D g2 = Theme.prepare(g);
        g2.setColor(Theme.INK_MUTED);
        g2.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        int x = getWidth() - 20;
        int y = getHeight() / 2 - 2;
        Path2D chevron = new Path2D.Double();
        chevron.moveTo(x - 4, y - 1);
        chevron.lineTo(x, y + 3);
        chevron.lineTo(x + 4, y - 1);
        g2.draw(chevron);
        g2.dispose();
    }
}
