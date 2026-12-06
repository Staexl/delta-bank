package com.delta.bank.ui;

import com.delta.bank.model.User;
import com.delta.bank.service.AuthService;
import com.delta.bank.service.BankService;
import com.delta.bank.ui.components.NavButton;
import com.delta.bank.ui.screens.AccountsScreen;
import com.delta.bank.ui.screens.DashboardScreen;
import com.delta.bank.ui.screens.HistoryScreen;
import com.delta.bank.ui.screens.InterestScreen;
import com.delta.bank.ui.screens.LoginScreen;
import com.delta.bank.ui.screens.OpenAccountScreen;
import com.delta.bank.ui.screens.Screen;
import com.delta.bank.ui.screens.TransactScreen;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The one and only window.
 *
 * <p>The original opened a new {@code JFrame} for every screen and moved between them with
 * {@code new mainpage().setVisible(true); setVisible(false);} — which built a fresh copy of
 * the destination each time and merely hid the source, so nothing was ever disposed and
 * abandoned frames accumulated for the life of the process. Every frame also carried
 * {@code EXIT_ON_CLOSE}, so closing any one of them killed the application.</p>
 *
 * <p>Here there is a single frame with a {@code CardLayout}. Screens are built once and
 * reused; {@link Screen#onShow()} refreshes their data when they come to the front.</p>
 */
public final class MainWindow extends JFrame implements AppContext.Navigator {

    private static final long serialVersionUID = 1L;

    private final AppContext ctx;
    private final CardLayout root = new CardLayout();
    private final JPanel rootPanel = new JPanel(root);
    private final CardLayout content = new CardLayout();
    private final JPanel contentPanel = new JPanel(content);

    private final Map<String, Screen> screens = new LinkedHashMap<>();
    private final Map<String, NavButton> navButtons = new LinkedHashMap<>();
    private final LoginScreen loginScreen;
    private final JLabel sessionLabel = new JLabel();

    public MainWindow(BankService bank, AuthService auth) {
        this.ctx = new AppContext(bank, auth);
        ctx.setNavigator(this);

        setTitle("Delta Bank — Terminal");
        setDefaultCloseOperation(EXIT_ON_CLOSE);   // the only window, so this is correct here
        setMinimumSize(new Dimension(1060, 680));
        setSize(new Dimension(1280, 800));
        setLocationRelativeTo(null);

        loginScreen = new LoginScreen(auth, this::onSignedIn);

        rootPanel.add(loginScreen, "login");
        rootPanel.add(shell(), "shell");
        setContentPane(rootPanel);
        root.show(rootPanel, "login");

        javax.swing.SwingUtilities.invokeLater(loginScreen::focusFirstField);
    }

    // --------------------------------------------------------------------- shell

    private JPanel shell() {
        register(new DashboardScreen(ctx));
        register(new AccountsScreen(ctx));
        register(new OpenAccountScreen(ctx));
        register(new TransactScreen(ctx));
        register(new HistoryScreen(ctx));
        register(new InterestScreen(ctx));

        contentPanel.setBackground(Theme.CANVAS);

        JPanel shell = new JPanel(new BorderLayout());
        shell.setBackground(Theme.CANVAS);
        shell.add(sidebar(), BorderLayout.WEST);
        shell.add(contentPanel, BorderLayout.CENTER);
        return shell;
    }

    private void register(Screen screen) {
        screens.put(screen.id(), screen);
        contentPanel.add(screen, screen.id());
    }

    private JPanel sidebar() {
        JPanel bar = new JPanel();
        bar.setBackground(Theme.SIDEBAR);
        bar.setLayout(new BoxLayout(bar, BoxLayout.Y_AXIS));
        bar.setPreferredSize(new Dimension(232, 10));
        bar.setBorder(BorderFactory.createEmptyBorder(Theme.SPACE_5, 0, Theme.SPACE_4, 0));

        JLabel wordmark = new JLabel("DELTA");
        wordmark.setFont(Theme.H1);
        wordmark.setForeground(Color.WHITE);

        JPanel lockup = new JPanel();
        lockup.setOpaque(false);
        lockup.setLayout(new BoxLayout(lockup, BoxLayout.X_AXIS));
        lockup.setAlignmentX(LEFT_ALIGNMENT);
        lockup.setBorder(BorderFactory.createEmptyBorder(0, Theme.SPACE_4, 0, 0));
        lockup.add(new com.delta.bank.ui.components.Mark(22, Color.WHITE));
        lockup.add(Box.createHorizontalStrut(Theme.SPACE_2));
        lockup.add(wordmark);
        lockup.add(Box.createHorizontalGlue());
        lockup.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));

        JLabel sub = new JLabel("BANKING TERMINAL");
        sub.setFont(Theme.SMALL);
        sub.setForeground(Theme.SIDEBAR_INK_MUTED);
        sub.setAlignmentX(LEFT_ALIGNMENT);
        sub.setBorder(BorderFactory.createEmptyBorder(6, Theme.SPACE_4, Theme.SPACE_5, 0));

        bar.add(lockup);
        bar.add(sub);

        bar.add(nav("Overview", AppContext.DASHBOARD, NavButton.Glyph.HOME));
        bar.add(nav("Accounts", AppContext.ACCOUNTS, NavButton.Glyph.ACCOUNTS));
        bar.add(nav("Transactions", AppContext.TRANSACT, NavButton.Glyph.TRANSACT));
        bar.add(nav("Ledger", AppContext.HISTORY, NavButton.Glyph.HISTORY));
        bar.add(nav("Interest", AppContext.INTEREST, NavButton.Glyph.INTEREST));

        bar.add(Box.createVerticalGlue());

        sessionLabel.setFont(Theme.SMALL);
        sessionLabel.setForeground(Theme.SIDEBAR_INK_MUTED);
        sessionLabel.setAlignmentX(LEFT_ALIGNMENT);
        sessionLabel.setBorder(BorderFactory.createEmptyBorder(
                Theme.SPACE_3, Theme.SPACE_4, Theme.SPACE_2, Theme.SPACE_3));

        JPanel rule = new JPanel();
        rule.setBackground(Theme.SIDEBAR_RULE);
        rule.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        rule.setAlignmentX(LEFT_ALIGNMENT);

        bar.add(rule);
        bar.add(sessionLabel);

        NavButton signOut = new NavButton("Sign out", "sign-out", NavButton.Glyph.EXIT)
                .onClick(e -> signOut());
        signOut.setAlignmentX(LEFT_ALIGNMENT);
        bar.add(signOut);
        return bar;
    }

    private NavButton nav(String label, String screenId, NavButton.Glyph glyph) {
        NavButton button = new NavButton(label, screenId, glyph).onClick(e -> go(screenId));
        button.setAlignmentX(LEFT_ALIGNMENT);
        navButtons.put(screenId, button);
        return button;
    }

    // ---------------------------------------------------------------- navigation

    @Override
    public void go(String screenId) {
        Screen screen = screens.get(screenId);
        if (screen == null) {
            return;
        }
        content.show(contentPanel, screenId);
        screen.onShow();

        // "Open an account" is reached from the accounts register, so light that entry up.
        String highlight = AppContext.OPEN_ACCOUNT.equals(screenId) ? AppContext.ACCOUNTS : screenId;
        navButtons.forEach((id, button) -> button.setActive(id.equals(highlight)));
    }

    /** Moves keyboard focus to a sidebar entry. Used by the screenshot tool. */
    void focusNav(String screenId) {
        NavButton button = navButtons.get(screenId);
        if (button != null) {
            button.requestFocusInWindow();
        }
    }

    @Override
    public void transactFor(long accountNumber) {
        go(AppContext.TRANSACT);
        ((TransactScreen) screens.get(AppContext.TRANSACT)).prefill(accountNumber);
    }

    @Override
    public void historyFor(long accountNumber) {
        go(AppContext.HISTORY);
        ((HistoryScreen) screens.get(AppContext.HISTORY)).filterTo(accountNumber);
    }

    @Override
    public void signOut() {
        ctx.setUser(null);
        loginScreen.refreshMode();
        root.show(rootPanel, "login");
        loginScreen.focusFirstField();
    }

    /**
     * Swaps the login card for the application shell.
     *
     * <p>Package-private rather than private so the development screenshot tool can open the
     * shell without simulating keystrokes. Nothing outside this package can call it.</p>
     */
    void onSignedIn(User user) {
        ctx.setUser(user);
        sessionLabel.setToolTipText("Data is stored in " + ctx.bank().dataLocation());
        sessionLabel.setText("<html>Signed in as<br><b style='color:#E7ECF7'>"
                + user.username() + "</b> · " + user.role() + "</html>");
        root.show(rootPanel, "shell");
        go(AppContext.DASHBOARD);
    }
}
