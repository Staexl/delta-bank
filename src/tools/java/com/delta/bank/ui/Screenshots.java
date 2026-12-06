package com.delta.bank.ui;

import com.delta.bank.model.Account;
import com.delta.bank.model.AccountType;
import com.delta.bank.model.Money;
import com.delta.bank.model.User;
import com.delta.bank.service.AuthService;
import com.delta.bank.service.BankService;
import com.delta.bank.store.FileBankRepository;

import javax.imageio.ImageIO;
import java.awt.Dimension;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;

/**
 * Development tool: seeds a throwaway bank, opens the window and writes a PNG of every
 * screen. Not part of the shipped application — it lives under {@code src/tools}.
 *
 * <pre>  .\build.ps1 shots [output-directory]</pre>
 */
public final class Screenshots {

    private Screenshots() {
    }

    public static void main(String[] args) throws Exception {
        Path out = Path.of(args.length > 0 ? args[0] : "docs/screenshots");
        Files.createDirectories(out);

        Path dataDir = Files.createTempDirectory("delta-bank-shots");
        FileBankRepository repository = new FileBankRepository(dataDir);
        BankService bank = new BankService(repository);
        AuthService auth = new AuthService(repository);
        User admin = auth.createFirstAdministrator("o.elatty",
                "correct-horse-7".toCharArray(), "correct-horse-7".toCharArray());
        System.out.println("  seeded " + com.delta.bank.service.DemoData.seed(bank)
                + " sample accounts, " + bank.history().size() + " ledger entries");

        Theme.installHints();
        final MainWindow[] holder = new MainWindow[1];
        javax.swing.SwingUtilities.invokeAndWait(() -> {
            Theme.install();
            MainWindow window = new MainWindow(bank, auth);
            window.setSize(new Dimension(1280, 820));
            window.setVisible(true);
            holder[0] = window;
        });
        MainWindow window = holder[0];

        capture(window, out, "01-login");

        javax.swing.SwingUtilities.invokeAndWait(() -> window.onSignedIn(admin));
        capture(window, out, "02-overview");

        long first = bank.allAccounts().stream()
                .min(Comparator.comparingLong(Account::number))
                .map(Account::number).orElse(0L);

        show(window, AppContext.ACCOUNTS);
        capture(window, out, "03-accounts");

        show(window, AppContext.OPEN_ACCOUNT);
        capture(window, out, "04-open-account");

        javax.swing.SwingUtilities.invokeAndWait(() -> {
            window.transactFor(first);
            window.focusNav(AppContext.TRANSACT);
        });
        capture(window, out, "05-transact");

        // Drive a real deposit through the UI rather than the service: fill the amount field
        // and click the button, exactly as a teller would. This is the only check that the
        // handler wiring works; unit tests cannot reach inside a Swing event handler.
        javax.swing.SwingUtilities.invokeAndWait(() -> {
            Money before = bank.requireAccount(first, null).balance();
            typeInto(window, "0.00", "250.00");
            click(window, "Deposit");
            Money after = bank.requireAccount(first, null).balance();
            if (!after.equals(before.plus(Money.parse("250.00")))) {
                throw new IllegalStateException(
                        "clicking Deposit did not move the balance: " + before + " -> " + after);
            }
            System.out.println("  deposit through the UI: " + before + " -> " + after);
        });
        capture(window, out, "05b-transact-done");

        show(window, AppContext.HISTORY);
        capture(window, out, "06-ledger");

        show(window, AppContext.INTEREST);
        capture(window, out, "07-interest");

        javax.swing.SwingUtilities.invokeAndWait(window::dispose);

        // A second, empty bank so first-run setup and the empty state can be captured too.
        Path emptyDir = Files.createTempDirectory("delta-bank-first-run");
        FileBankRepository emptyStore = new FileBankRepository(emptyDir);
        AuthService emptyAuth = new AuthService(emptyStore);
        javax.swing.SwingUtilities.invokeAndWait(() -> {
            MainWindow setup = new MainWindow(new BankService(emptyStore), emptyAuth);
            setup.setSize(new Dimension(1280, 820));
            setup.setVisible(true);
            holder[0] = setup;
        });
        capture(holder[0], out, "00-first-run");

        User freshAdmin = emptyAuth.createFirstAdministrator("teller",
                "correct-horse-7".toCharArray(), "correct-horse-7".toCharArray());
        javax.swing.SwingUtilities.invokeAndWait(() -> holder[0].onSignedIn(freshAdmin));
        capture(holder[0], out, "08-empty-state");
        javax.swing.SwingUtilities.invokeAndWait(holder[0]::dispose);

        deleteTree(emptyDir);
        deleteTree(dataDir);
        System.out.println("Screenshots written to " + out.toAbsolutePath());
        System.exit(0);
    }

    /** Finds the text field carrying a given placeholder and types into it. */
    private static void typeInto(java.awt.Container root, String placeholder, String text) {
        for (java.awt.Component child : root.getComponents()) {
            if (child instanceof com.delta.bank.ui.components.Inputs.Text field
                    && placeholder.equals(field.placeholderText())) {
                field.setText(text);
                return;
            }
            if (child instanceof java.awt.Container container) {
                typeInto(container, placeholder, text);
            }
        }
    }

    /** Finds a visible, enabled button by its label and clicks it. */
    private static boolean click(java.awt.Container root, String label) {
        for (java.awt.Component child : root.getComponents()) {
            if (child instanceof javax.swing.AbstractButton button
                    && label.equals(button.getText())
                    && button.isEnabled() && button.isShowing()) {
                button.doClick();
                return true;
            }
            if (child instanceof java.awt.Container container && click(container, label)) {
                return true;
            }
        }
        return false;
    }

    private static void show(MainWindow window, String screenId) throws Exception {
        javax.swing.SwingUtilities.invokeAndWait(() -> {
            window.go(screenId);
            // Programmatic navigation leaves focus wherever it was, which would put a focus
            // ring on the wrong sidebar entry in the capture. A real click moves it.
            window.focusNav(screenId);
        });
    }

    /** Paints the realised window into an image sized to its content, not its outer frame. */
    private static void capture(MainWindow window, Path out, String name) throws Exception {
        Thread.sleep(320);   // let layout, banners and table sorting settle
        var pane = window.getContentPane();
        BufferedImage image = new BufferedImage(pane.getWidth(), pane.getHeight(),
                BufferedImage.TYPE_INT_RGB);
        javax.swing.SwingUtilities.invokeAndWait(() -> {
            var g = image.createGraphics();
            pane.paint(g);
            g.dispose();
        });
        File file = out.resolve(name + ".png").toFile();
        ImageIO.write(image, "png", file);
        System.out.println("  wrote " + file);
    }

    private static void deleteTree(Path dir) {
        try (var walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                    // Temp files are the OS's problem after this.
                }
            });
        } catch (IOException ignored) {
            // Same.
        }
    }
}
