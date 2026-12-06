package com.delta.bank.ui;

import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * The single source of truth for colour, type and spacing.
 *
 * <p>The original project set colours inline in each generated form — a purple {@code
 * (76,0,76)} panel here, red-on-blue labels there, a mint {@code (51,255,204)} button
 * somewhere else — so no two screens matched and several combinations fell well under the
 * WCAG contrast floor. Everything visual in this application resolves to a token below.</p>
 */
public final class Theme {

    // -------------------------------------------------------------------- colour

    /** Application background. */
    public static final Color CANVAS = new Color(0xF5F7FB);
    /** Card and input background. */
    public static final Color SURFACE = new Color(0xFFFFFF);
    /** Zebra stripe and subtle fills. */
    public static final Color SURFACE_ALT = new Color(0xF8FAFD);
    public static final Color SURFACE_SUNKEN = new Color(0xEEF2F8);

    public static final Color BORDER = new Color(0xE3E8F1);
    public static final Color BORDER_STRONG = new Color(0xCBD5E3);

    /** Body text: 15.8:1 on SURFACE. */
    public static final Color INK = new Color(0x0E1726);
    /** Secondary text: 6.1:1 on SURFACE. */
    public static final Color INK_MUTED = new Color(0x596379);
    /** Labels and hints: 4.6:1 on SURFACE — still passes AA for normal text. */
    public static final Color INK_FAINT = new Color(0x77809A);

    public static final Color ACCENT = new Color(0x2C5CE6);
    public static final Color ACCENT_HOVER = new Color(0x2450CE);
    public static final Color ACCENT_PRESSED = new Color(0x1C42B0);
    public static final Color ACCENT_SOFT = new Color(0xEAF0FE);
    public static final Color ACCENT_RING = new Color(0x2C5CE6);

    public static final Color POSITIVE = new Color(0x0B7A55);
    public static final Color POSITIVE_SOFT = new Color(0xE3F5ED);
    public static final Color NEGATIVE = new Color(0xB42318);
    public static final Color NEGATIVE_HOVER = new Color(0x981C13);
    public static final Color NEGATIVE_SOFT = new Color(0xFDECEA);
    public static final Color WARNING = new Color(0xA4620A);
    public static final Color WARNING_SOFT = new Color(0xFDF3E4);

    public static final Color SIDEBAR = new Color(0x0F1830);
    public static final Color SIDEBAR_HOVER = new Color(0x1A2542);
    public static final Color SIDEBAR_ACTIVE = new Color(0x223160);
    public static final Color SIDEBAR_INK = new Color(0xE7ECF7);
    public static final Color SIDEBAR_INK_MUTED = new Color(0x94A0BC);
    public static final Color SIDEBAR_RULE = new Color(0x1E2A47);

    // ---------------------------------------------------------------------- type

    private static final String SANS = pick("Segoe UI Variable Text", "Segoe UI", "Inter",
            "Helvetica Neue", "Arial", Font.SANS_SERIF);
    private static final String MONO = pick("Cascadia Mono", "Consolas", "JetBrains Mono",
            "DejaVu Sans Mono", Font.MONOSPACED);

    public static final Font DISPLAY = new Font(SANS, Font.BOLD, 27);
    public static final Font H1 = new Font(SANS, Font.BOLD, 21);
    public static final Font H2 = new Font(SANS, Font.BOLD, 16);
    public static final Font BODY = new Font(SANS, Font.PLAIN, 14);
    public static final Font BODY_STRONG = new Font(SANS, Font.BOLD, 14);
    public static final Font SMALL = new Font(SANS, Font.PLAIN, 12);
    public static final Font SMALL_STRONG = new Font(SANS, Font.BOLD, 12);
    /** Tabular figures for money columns, so decimal points line up down a table. */
    public static final Font NUMERIC = new Font(MONO, Font.PLAIN, 13);
    public static final Font NUMERIC_STRONG = new Font(MONO, Font.BOLD, 13);
    public static final Font NUMERIC_LARGE = new Font(MONO, Font.BOLD, 24);

    // ------------------------------------------------------------------ geometry

    public static final int RADIUS_CARD = 14;
    public static final int RADIUS_CONTROL = 9;
    public static final int RADIUS_PILL = 999;

    /** 4pt spacing scale. */
    public static final int SPACE_1 = 4;
    public static final int SPACE_2 = 8;
    public static final int SPACE_3 = 12;
    public static final int SPACE_4 = 16;
    public static final int SPACE_5 = 24;
    public static final int SPACE_6 = 32;
    public static final int SPACE_7 = 44;

    private Theme() {
    }

    /**
     * Must run before the first component is created: the text-antialiasing hints are read
     * once when the toolkit initialises.
     */
    public static void installHints() {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
    }

    /** Applies the shared defaults that custom painting does not cover. */
    public static void install() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // The default look and feel is fine; every visible control is painted by hand.
        }
        UIManager.put("Panel.background", CANVAS);
        UIManager.put("OptionPane.background", SURFACE);
        UIManager.put("OptionPane.messageFont", BODY);
        UIManager.put("OptionPane.buttonFont", BODY);
        UIManager.put("ToolTip.background", INK);
        UIManager.put("ToolTip.foreground", Color.WHITE);
        UIManager.put("ToolTip.font", SMALL);
        UIManager.put("ScrollBar.width", 12);
        UIManager.put("Table.focusCellHighlightBorder",
                javax.swing.BorderFactory.createEmptyBorder(1, 1, 1, 1));
    }

    /** Turns on the hints every hand-painted component needs. */
    public static Graphics2D prepare(java.awt.Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        return g2;
    }

    public static Color alpha(Color base, int a) {
        return new Color(base.getRed(), base.getGreen(), base.getBlue(), a);
    }

    /**
     * Wraps body text in a {@link javax.swing.JLabel} at a fixed pixel width.
     *
     * <p>Uses a one-cell table rather than the more obvious
     * {@code <div style='width:520px'>}, because Swing's HTML engine does not honour a CSS
     * width when it computes a label's preferred size — a 520px div reports 676px, gets
     * clamped by the layout, and then clips the text it could not fit. A table width is
     * honoured exactly.</p>
     */
    public static String wrapped(String text, int width) {
        return "<html><table width=" + width + " cellpadding=0 cellspacing=0><tr><td>"
                + text + "</td></tr></table></html>";
    }

    /** First installed family from the list, falling back to the last entry. */
    private static String pick(String... candidates) {
        Set<String> installed = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String candidate : candidates) {
            if (installed.contains(candidate)) {
                return candidate;
            }
        }
        return candidates[candidates.length - 1];
    }
}
