package com.delta.bank.ui.screens;

import com.delta.bank.service.BankException;
import com.delta.bank.store.DataStoreException;
import com.delta.bank.ui.AppContext;
import com.delta.bank.ui.Theme;
import com.delta.bank.ui.components.Banner;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Dimension;

/**
 * Shared frame for every screen inside the application shell: a title block, a slot for
 * header actions, an inline status banner and a scrolling body.
 */
public abstract class Screen extends JPanel {

    private static final long serialVersionUID = 1L;

    protected final AppContext ctx;
    protected final Banner banner = new Banner();

    private final JLabel titleLabel = new JLabel();
    private final JLabel subtitleLabel = new JLabel();
    private final JPanel actions = new JPanel();
    private final JPanel bodyHolder = new JPanel(new BorderLayout());

    protected Screen(AppContext ctx, String title, String subtitle) {
        this.ctx = ctx;
        setLayout(new BorderLayout());
        setBackground(Theme.CANVAS);
        setBorder(BorderFactory.createEmptyBorder(
                Theme.SPACE_6, Theme.SPACE_6, Theme.SPACE_6, Theme.SPACE_6));

        titleLabel.setText(title);
        titleLabel.setFont(Theme.DISPLAY);
        titleLabel.setForeground(Theme.INK);

        subtitleLabel.setText(subtitle);
        subtitleLabel.setFont(Theme.BODY);
        subtitleLabel.setForeground(Theme.INK_MUTED);
        subtitleLabel.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titleLabel.setAlignmentX(LEFT_ALIGNMENT);
        subtitleLabel.setAlignmentX(LEFT_ALIGNMENT);
        titles.add(titleLabel);
        titles.add(subtitleLabel);

        actions.setOpaque(false);
        actions.setLayout(new BoxLayout(actions, BoxLayout.X_AXIS));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(titles, BorderLayout.WEST);
        header.add(actions, BorderLayout.EAST);
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, Theme.SPACE_5, 0));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        header.setAlignmentX(LEFT_ALIGNMENT);
        banner.setAlignmentX(LEFT_ALIGNMENT);
        top.add(header);
        top.add(banner);
        top.add(Box.createVerticalStrut(Theme.SPACE_4));

        bodyHolder.setOpaque(false);

        add(top, BorderLayout.NORTH);
        add(bodyHolder, BorderLayout.CENTER);
    }

    /** Adds a control to the right of the title, e.g. a primary action button. */
    protected void headerAction(JComponent component) {
        if (actions.getComponentCount() > 0) {
            actions.add(Box.createHorizontalStrut(Theme.SPACE_2));
        }
        actions.add(component);
    }

    protected void setSubtitle(String text) {
        subtitleLabel.setText(text);
    }

    protected void setBody(JComponent component) {
        bodyHolder.removeAll();
        bodyHolder.add(component, BorderLayout.CENTER);
        bodyHolder.revalidate();
        bodyHolder.repaint();
    }

    /** Wraps a component in a scroller styled for the canvas rather than a table. */
    protected JScrollPane scrollable(JComponent component) {
        JScrollPane pane = new JScrollPane(component,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        pane.setBorder(BorderFactory.createEmptyBorder());
        pane.setOpaque(false);
        pane.getViewport().setOpaque(false);
        pane.getVerticalScrollBar().setUnitIncrement(18);
        com.delta.bank.ui.components.Tables.flatScrollBars(pane);
        return pane;
    }

    /** A left-aligned vertical stack, the layout most forms want. */
    protected static JPanel column() {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setAlignmentX(LEFT_ALIGNMENT);
        return panel;
    }

    protected static JLabel heading(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.H2);
        label.setForeground(Theme.INK);
        label.setAlignmentX(LEFT_ALIGNMENT);
        return label;
    }

    protected static JLabel caption(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.SMALL);
        label.setForeground(Theme.INK_MUTED);
        label.setAlignmentX(LEFT_ALIGNMENT);
        return label;
    }

    /** Keeps a component from stretching vertically inside a {@code BoxLayout}. */
    protected static <T extends JComponent> T fixHeight(T component) {
        component.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                component.getPreferredSize().height));
        return component;
    }

    /**
     * Runs an action, turning a rule violation into a banner rather than a stack trace.
     * Every button handler in the application goes through here, which is why no screen
     * contains a try/catch of its own.
     */
    protected void attempt(Runnable action) {
        try {
            banner.clear();
            action.run();
        } catch (BankException e) {
            banner.error(e.getMessage());
        } catch (DataStoreException e) {
            banner.error("The change could not be saved: " + e.getMessage()
                    + " Nothing was applied.");
        }
    }

    /** The {@code CardLayout} key for this screen. */
    public abstract String id();

    /** Called every time the screen becomes visible; refresh data here. */
    public void onShow() {
    }
}
