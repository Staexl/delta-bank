package com.delta.bank;

import com.delta.bank.service.AuthService;
import com.delta.bank.service.BankService;
import com.delta.bank.store.FileBankRepository;
import com.delta.bank.ui.MainWindow;
import com.delta.bank.ui.Theme;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/**
 * Entry point.
 *
 * <p>The original had a {@code main} in every one of its eleven classes, each installing
 * Nimbus and opening its own window, and the project's configured main class was a console
 * demo that printed four fake accounts to standard output. There is one entry point here.</p>
 *
 * <p>Run with {@code -Ddelta.data.dir=<path>} to keep the data somewhere other than
 * {@code ./data}.</p>
 */
public final class App {

    private App() {
    }

    public static void main(String[] args) {
        Theme.installHints();

        SwingUtilities.invokeLater(() -> {
            Theme.install();
            try {
                FileBankRepository repository = FileBankRepository.defaultLocation();
                BankService bank = new BankService(repository);
                AuthService auth = new AuthService(repository);

                // -Ddelta.demo=true fills an empty bank with a sample branch before the
                // window opens. It never touches a data folder that already has accounts in
                // it, so it cannot overwrite real records.
                if (Boolean.getBoolean("delta.demo")) {
                    int created = com.delta.bank.service.DemoData.seed(bank);
                    System.out.println(created > 0
                            ? "Seeded a sample branch of " + created + " accounts into "
                              + bank.dataLocation()
                            : "Data folder already has accounts; left it alone.");
                }

                new MainWindow(bank, auth).setVisible(true);
            } catch (RuntimeException e) {
                // A corrupt or unreadable data file is the one failure the user must see
                // before the window opens, because nothing else will work without it.
                JOptionPane.showMessageDialog(null,
                        "Delta Bank could not start.\n\n" + e.getMessage(),
                        "Startup failed", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
        });
    }
}
