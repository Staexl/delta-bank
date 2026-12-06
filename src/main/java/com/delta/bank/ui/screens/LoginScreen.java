package com.delta.bank.ui.screens;

import com.delta.bank.model.User;
import com.delta.bank.service.AuthService;
import com.delta.bank.service.BankException;
import com.delta.bank.service.PasswordHasher;
import com.delta.bank.ui.Theme;
import com.delta.bank.ui.components.Banner;
import com.delta.bank.ui.components.Btn;
import com.delta.bank.ui.components.Field;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.util.List;
import java.util.function.Consumer;

/**
 * Sign-in, and the one-time administrator setup that replaces hardcoded credentials.
 *
 * <p>Hashing is deliberately slow, so it runs on a {@link SwingWorker} rather than on the
 * event dispatch thread. The original did its work inline in the button handler; with a real
 * hash that would freeze the window for half a second on every attempt.</p>
 */
public final class LoginScreen extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final int FORM_WIDTH = 420;

    private final AuthService auth;
    private final Consumer<User> onSignedIn;
    private final Banner banner = new Banner();

    private final Field username = Field.text("username", "Username", "teller");
    private final Field password = Field.secret("password", "Password");
    private final Field confirm = Field.secret("confirm", "Confirm password");
    private final List<Field> fields = List.of(username, password, confirm);

    private final JLabel headline = new JLabel();
    private final JLabel subhead = new JLabel();
    private final Btn submit = Btn.primary("Sign in").wide();

    private JPanel form;
    private boolean firstRun;

    public LoginScreen(AuthService auth, Consumer<User> onSignedIn) {
        this.auth = auth;
        this.onSignedIn = onSignedIn;
        setLayout(new BorderLayout());
        setBackground(Theme.CANVAS);

        add(brandPanel(), BorderLayout.WEST);
        add(formPanel(), BorderLayout.CENTER);
        refreshMode();
    }

    /** Re-reads whether an administrator exists; call before showing the screen. */
    public void refreshMode() {
        firstRun = auth.needsFirstRunSetup();
        confirm.setVisible(firstRun);
        headline.setText(firstRun ? "Set up this terminal" : "Sign in");
        // Wrapped at the form's own width: as one long line the label ellipsised, and its
        // oversized preferred width dragged the whole form off-centre.
        subhead.setText(Theme.wrapped(firstRun
                ? "No operator exists yet. Choose the administrator credentials &mdash; they "
                  + "are salted, hashed and stored on this machine, never written into the code."
                : "Enter your operator credentials to open the banking terminal.", FORM_WIDTH));
        submit.setText(firstRun ? "Create administrator" : "Sign in");
        fields.forEach(Field::clearError);
        banner.clear();
        username.setValue("");
        password.setValue("");
        confirm.setValue("");
        // The confirm field appears only during first-run setup, so the height the glue
        // centres around has to be recomputed each time the mode changes.
        form.setMaximumSize(new Dimension(FORM_WIDTH, form.getPreferredSize().height));
        revalidate();
        repaint();
    }

    public void focusFirstField() {
        username.focus();
    }

    // -------------------------------------------------------------------- layout

    /** The navy panel: brand mark, wordmark and a short line about what this is. */
    private JPanel brandPanel() {
        JPanel brand = new JPanel() {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = Theme.prepare(g);
                g2.setPaint(new GradientPaint(0, 0, new Color(0x101B38),
                        0, getHeight(), new Color(0x1B2C58)));
                g2.fillRect(0, 0, getWidth(), getHeight());

                // A large, very faint delta behind the text, as a watermark.
                g2.setColor(Theme.alpha(Color.WHITE, 12));
                int cx = getWidth() / 2;
                int cy = getHeight() / 2 + 40;
                java.awt.geom.Path2D delta = new java.awt.geom.Path2D.Double();
                delta.moveTo(cx, cy - 150);
                delta.lineTo(cx + 160, cy + 120);
                delta.lineTo(cx - 160, cy + 120);
                delta.closePath();
                g2.fill(delta);
                g2.dispose();
            }
        };
        brand.setPreferredSize(new Dimension(400, 10));
        brand.setLayout(new BoxLayout(brand, BoxLayout.Y_AXIS));
        brand.setBorder(BorderFactory.createEmptyBorder(
                Theme.SPACE_7, Theme.SPACE_6, Theme.SPACE_6, Theme.SPACE_6));

        JLabel wordmark = new JLabel("DELTA");
        wordmark.setFont(Theme.DISPLAY.deriveFont(30f));
        wordmark.setForeground(Color.WHITE);

        JPanel lockup = new JPanel();
        lockup.setOpaque(false);
        lockup.setLayout(new BoxLayout(lockup, BoxLayout.X_AXIS));
        lockup.setAlignmentX(LEFT_ALIGNMENT);
        lockup.add(new com.delta.bank.ui.components.Mark(30, Color.WHITE));
        lockup.add(Box.createHorizontalStrut(Theme.SPACE_3));
        lockup.add(wordmark);
        lockup.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));

        JLabel tagline = new JLabel("BANKING TERMINAL");
        tagline.setFont(Theme.SMALL_STRONG);
        tagline.setForeground(new Color(0x8FA3D0));
        tagline.setAlignmentX(LEFT_ALIGNMENT);
        tagline.setBorder(BorderFactory.createEmptyBorder(10, 2, 0, 0));

        JLabel pitch = new JLabel(Theme.wrapped(
                "Accounts, transfers and interest, with every balance change written to an "
                + "auditable ledger.", 296));
        pitch.setFont(Theme.BODY);
        pitch.setForeground(new Color(0xB9C6E4));
        pitch.setAlignmentX(LEFT_ALIGNMENT);
        pitch.setBorder(BorderFactory.createEmptyBorder(Theme.SPACE_6, 0, 0, 0));

        brand.add(lockup);
        brand.add(tagline);
        brand.add(pitch);
        brand.add(Box.createVerticalGlue());
        return brand;
    }

    @SuppressWarnings("this-escape")
    private JPanel formPanel() {
        headline.setFont(Theme.DISPLAY);
        headline.setForeground(Theme.INK);
        headline.setAlignmentX(LEFT_ALIGNMENT);

        subhead.setFont(Theme.BODY);
        subhead.setForeground(Theme.INK_MUTED);
        subhead.setAlignmentX(LEFT_ALIGNMENT);
        subhead.setBorder(BorderFactory.createEmptyBorder(Theme.SPACE_2, 0, Theme.SPACE_5, 0));

        submit.onClick(e -> submit());
        submit.setAlignmentX(LEFT_ALIGNMENT);

        form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setAlignmentX(LEFT_ALIGNMENT);

        banner.setAlignmentX(LEFT_ALIGNMENT);
        form.add(headline);
        form.add(subhead);
        form.add(banner);
        form.add(Box.createVerticalStrut(Theme.SPACE_3));
        form.add(username);
        form.add(Box.createVerticalStrut(Theme.SPACE_4));
        form.add(password);
        form.add(Box.createVerticalStrut(Theme.SPACE_4));
        form.add(confirm);
        form.add(Box.createVerticalStrut(Theme.SPACE_5));
        form.add(submit);

        // Enter submits from any field.
        for (Field field : fields) {
            if (field.input() instanceof javax.swing.text.JTextComponent text) {
                text.addKeyListener(new java.awt.event.KeyAdapter() {
                    @Override
                    public void keyPressed(java.awt.event.KeyEvent e) {
                        if (e.getKeyCode() == java.awt.event.KeyEvent.VK_ENTER) {
                            submit();
                        }
                    }
                });
            }
        }

        // Fixing the width stops the fields stretching across the pane; capping the height
        // to what the form actually needs is what lets the surrounding glue centre it.
        form.setMaximumSize(new Dimension(FORM_WIDTH, form.getPreferredSize().height));

        JPanel stack = new JPanel();
        stack.setOpaque(false);
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
        stack.add(Box.createVerticalGlue());
        stack.add(form);
        stack.add(Box.createVerticalGlue());

        JPanel centred = new JPanel();
        centred.setBackground(Theme.CANVAS);
        centred.setLayout(new BoxLayout(centred, BoxLayout.X_AXIS));
        centred.add(Box.createHorizontalGlue());
        centred.add(stack);
        centred.add(Box.createHorizontalGlue());
        return centred;
    }

    // -------------------------------------------------------------------- submit

    private void submit() {
        fields.forEach(Field::clearError);
        banner.clear();

        char[] typed = password.asSecret().getPassword();
        char[] typedConfirm = firstRun ? confirm.asSecret().getPassword() : null;
        String user = username.value();

        submit.setEnabled(false);
        submit.setText(firstRun ? "Creating…" : "Signing in…");

        // PBKDF2 at 600,000 iterations takes a noticeable fraction of a second; doing it on
        // the event dispatch thread would visibly freeze the window.
        new SwingWorker<User, Void>() {
            @Override
            protected User doInBackground() {
                return firstRun
                        ? auth.createFirstAdministrator(user, typed, typedConfirm)
                        : auth.signIn(user, typed);
            }

            @Override
            protected void done() {
                PasswordHasher.wipe(typed);
                PasswordHasher.wipe(typedConfirm);
                submit.setEnabled(true);
                submit.setText(firstRun ? "Create administrator" : "Sign in");
                try {
                    User signedIn = get();
                    password.setValue("");
                    onSignedIn.accept(signedIn);
                } catch (java.util.concurrent.ExecutionException e) {
                    showFailure(e.getCause());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    banner.error("Sign-in was interrupted. Try again.");
                }
            }
        }.execute();
    }

    private void showFailure(Throwable cause) {
        if (cause instanceof BankException failure) {
            fields.stream()
                  .filter(f -> f.name().equals(failure.field()))
                  .findFirst()
                  .ifPresentOrElse(f -> {
                      f.showError(failure.getMessage());
                      f.focus();
                  }, () -> banner.error(failure.getMessage()));
        } else {
            banner.error("Sign-in failed: " + cause.getMessage());
        }
    }
}
