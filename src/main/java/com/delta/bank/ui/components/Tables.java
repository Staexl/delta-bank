package com.delta.bank.ui.components;

import com.delta.bank.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/** Turns a stock {@link JTable} into something that belongs in this application. */
public final class Tables {

    private Tables() {
    }

    public static void style(JTable table) {
        table.setFont(Theme.BODY);
        table.setForeground(Theme.INK);
        table.setBackground(Theme.SURFACE);
        table.setRowHeight(42);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setSelectionBackground(Theme.ACCENT_SOFT);
        table.setSelectionForeground(Theme.INK);
        table.setAutoCreateRowSorter(true);
        table.setDefaultRenderer(Object.class, new Cell(SwingConstants.LEFT, Theme.BODY, null));

        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(0, 38));
        header.setDefaultRenderer(new HeaderCell());
    }

    /** Right-aligns a column and gives it the tabular figure font. */
    public static void numericColumn(JTable table, int columnIndex) {
        table.getColumnModel().getColumn(columnIndex)
             .setCellRenderer(new Cell(SwingConstants.RIGHT, Theme.NUMERIC, null));
    }

    /**
     * Tabular figures, left-aligned. For identifiers such as account numbers, which are
     * digits but are not quantities — right-aligning them reads as arithmetic.
     */
    public static void identifierColumn(JTable table, int columnIndex) {
        table.getColumnModel().getColumn(columnIndex)
             .setCellRenderer(new Cell(SwingConstants.LEFT, Theme.NUMERIC, null));
    }

    /** Fixes a column's width so the layout cannot squeeze its content into an ellipsis. */
    public static void width(JTable table, int columnIndex, int preferred, int minimum) {
        var column = table.getColumnModel().getColumn(columnIndex);
        column.setPreferredWidth(preferred);
        column.setMinWidth(minimum);
    }

    /** Right-aligned money that is green when it credits and red when it debits. */
    public static void signedMoneyColumn(JTable table, int columnIndex) {
        table.getColumnModel().getColumn(columnIndex)
             .setCellRenderer(new Cell(SwingConstants.RIGHT, Theme.NUMERIC_STRONG, value -> {
                 String text = String.valueOf(value);
                 if (text.startsWith("-")) {
                     return Theme.NEGATIVE;
                 }
                 return text.startsWith("+") ? Theme.POSITIVE : Theme.INK;
             }));
    }

    /** Renders an {@link com.delta.bank.model.AccountStatus} cell as a {@link Pill}. */
    public static void statusColumn(JTable table, int columnIndex) {
        table.getColumnModel().getColumn(columnIndex).setCellRenderer(new TableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                                                           boolean focused, int row, int column) {
                javax.swing.JPanel wrap = new javax.swing.JPanel(
                        new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 9));
                wrap.setBackground(background(t, selected, row));
                if (value instanceof com.delta.bank.model.AccountStatus status) {
                    wrap.add(Pill.forStatus(status));
                }
                return wrap;
            }
        });
    }

    public static JScrollPane scroll(JComponent content) {
        JScrollPane pane = new JScrollPane(content);
        pane.setBorder(BorderFactory.createEmptyBorder());
        pane.getViewport().setBackground(Theme.SURFACE);
        pane.setBackground(Theme.SURFACE);
        pane.getVerticalScrollBar().setUnitIncrement(18);
        flatScrollBars(pane);
        return pane;
    }

    public static void flatScrollBars(JScrollPane pane) {
        pane.getVerticalScrollBar().setUI(new FlatScrollBar());
        pane.getHorizontalScrollBar().setUI(new FlatScrollBar());
        pane.getVerticalScrollBar().setPreferredSize(new Dimension(11, 0));
        pane.getHorizontalScrollBar().setPreferredSize(new Dimension(0, 11));
        pane.getVerticalScrollBar().setOpaque(false);
        pane.getHorizontalScrollBar().setOpaque(false);
    }

    private static Color background(JTable table, boolean selected, int row) {
        if (selected) {
            return table.getSelectionBackground();
        }
        return row % 2 == 0 ? Theme.SURFACE : Theme.SURFACE_ALT;
    }

    /** Colours a cell's text from its value; {@code null} means "use the default ink". */
    private interface Tint {
        Color of(Object value);
    }

    private static final class Cell extends DefaultTableCellRenderer {

        private static final long serialVersionUID = 1L;

        private final int alignment;
        private final java.awt.Font font;
        private final Tint tint;

        Cell(int alignment, java.awt.Font font, Tint tint) {
            this.alignment = alignment;
            this.font = font;
            this.tint = tint;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            setHorizontalAlignment(alignment);
            setFont(font);
            setBackground(Tables.background(table, selected, row));
            setForeground(tint == null ? Theme.INK : tint.of(value));
            setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));
            // A narrow column ends in an ellipsis; the tooltip is how the rest is reachable.
            String text = value == null ? "" : value.toString();
            setToolTipText(text.isEmpty() ? null : text);
            return this;
        }
    }

    private static final class HeaderCell extends DefaultTableCellRenderer {

        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(
                    table, value, selected, focused, row, column);
            label.setFont(Theme.SMALL_STRONG);
            label.setForeground(Theme.INK_FAINT);
            label.setBackground(Theme.SURFACE);
            label.setOpaque(true);
            label.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                    BorderFactory.createEmptyBorder(0, 14, 0, 14)));
            label.setHorizontalAlignment(
                    table.getColumnName(column).matches("(?i).*(amount|balance)$")
                            ? SwingConstants.RIGHT : SwingConstants.LEFT);
            return label;
        }
    }

    /** A thin, rounded scroll bar with no arrow buttons. */
    private static final class FlatScrollBar extends BasicScrollBarUI {

        @Override
        protected void configureScrollBarColors() {
            trackColor = Theme.SURFACE;
        }

        @Override
        protected javax.swing.JButton createDecreaseButton(int orientation) {
            return zeroSizeButton();
        }

        @Override
        protected javax.swing.JButton createIncreaseButton(int orientation) {
            return zeroSizeButton();
        }

        private javax.swing.JButton zeroSizeButton() {
            javax.swing.JButton button = new javax.swing.JButton();
            Dimension none = new Dimension(0, 0);
            button.setPreferredSize(none);
            button.setMinimumSize(none);
            button.setMaximumSize(none);
            return button;
        }

        @Override
        protected void paintTrack(Graphics g, JComponent c, Rectangle bounds) {
            // Deliberately empty: an invisible track reads as less clutter.
        }

        @Override
        protected void paintThumb(Graphics g, JComponent c, Rectangle bounds) {
            if (bounds.isEmpty() || !scrollbar.isEnabled()) {
                return;
            }
            Graphics2D g2 = Theme.prepare(g);
            boolean active = isDragging || isThumbRollover();
            g2.setColor(active ? Theme.INK_FAINT : Theme.BORDER_STRONG);
            int inset = 3;
            g2.fillRoundRect(bounds.x + inset, bounds.y + inset,
                    bounds.width - 2 * inset, bounds.height - 2 * inset, 8, 8);
            g2.dispose();
        }

        @Override
        protected Dimension getMinimumThumbSize() {
            return new Dimension(11, 36);
        }
    }

    /** Convenience for building a scroll bar-free vertical scroller. */
    public static JScrollBar hiddenScrollBar() {
        JScrollBar bar = new JScrollBar();
        bar.setPreferredSize(new Dimension(0, 0));
        return bar;
    }
}
