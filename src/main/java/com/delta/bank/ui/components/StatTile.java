package com.delta.bank.ui.components;

import com.delta.bank.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import java.awt.Color;
import java.awt.Dimension;

/** A headline number with a caption, used across the top of the dashboard. */
public final class StatTile extends Card {

    private static final long serialVersionUID = 1L;

    private final JLabel captionLabel = new JLabel();
    private final JLabel valueLabel = new JLabel();
    private final JLabel noteLabel = new JLabel();

    public StatTile(String caption) {
        super(Theme.RADIUS_CARD);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        pad(Theme.SPACE_5, Theme.SPACE_5, Theme.SPACE_5, Theme.SPACE_5);

        captionLabel.setText(caption.toUpperCase());
        captionLabel.setFont(Theme.SMALL_STRONG);
        captionLabel.setForeground(Theme.INK_FAINT);
        captionLabel.setAlignmentX(LEFT_ALIGNMENT);

        valueLabel.setFont(Theme.NUMERIC_LARGE);
        valueLabel.setForeground(Theme.INK);
        valueLabel.setAlignmentX(LEFT_ALIGNMENT);
        valueLabel.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));

        noteLabel.setFont(Theme.SMALL);
        noteLabel.setForeground(Theme.INK_MUTED);
        noteLabel.setAlignmentX(LEFT_ALIGNMENT);
        noteLabel.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));

        add(captionLabel);
        add(valueLabel);
        add(noteLabel);
    }

    public StatTile value(String text) {
        valueLabel.setText(text);
        return this;
    }

    public StatTile value(String text, Color colour) {
        valueLabel.setText(text);
        valueLabel.setForeground(colour);
        return this;
    }

    public StatTile note(String text) {
        noteLabel.setText(text);
        return this;
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }
}
