package com.delta.bank;

import com.delta.bank.model.Account;
import com.delta.bank.model.AccountType;
import com.delta.bank.model.Money;
import com.delta.bank.service.BankService;
import com.delta.bank.store.Csv;
import com.delta.bank.store.DataStoreException;
import com.delta.bank.store.FileBankRepository;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;

/** CSV encoding and the round trip through real files on disk. */
public final class StoreTests {

    private StoreTests() {
    }

    public static void run() {
        csv();
        roundTrip();
        corruption();
    }

    private static void csv() {
        Check.suite("CSV encoding");

        Check.equal("a plain value is written as-is", "hello", Csv.encodeField("hello"));
        Check.equal("a value with a comma is quoted",
                "\"Fouad, Nadia\"", Csv.encodeField("Fouad, Nadia"));
        Check.equal("an embedded quote is doubled",
                "\"say \"\"hi\"\"\"", Csv.encodeField("say \"hi\""));
        Check.equal("newlines are flattened so every record stays on one line",
                "a b", Csv.encodeField("a\nb"));

        List<String> decoded = Csv.decodeRow("1,\"Fouad, Nadia\",\"say \"\"hi\"\"\",");
        Check.equal("a quoted row decodes into the right number of fields", 4, decoded.size());
        Check.equal("the comma inside quotes is preserved", "Fouad, Nadia", decoded.get(1));
        Check.equal("the doubled quote decodes back", "say \"hi\"", decoded.get(2));
        Check.equal("a trailing empty field is kept", "", decoded.get(3));
    }

    private static void roundTrip() {
        Check.suite("Files on disk");
        Path dir = null;
        try {
            dir = Files.createTempDirectory("delta-bank-test");
            FileBankRepository repository = new FileBankRepository(dir);
            BankService bank = new BankService(repository);

            Account a = bank.openAccount("Fouad, Nadia", "nadia@example.com", "+201009998877",
                    AccountType.SAVINGS, Money.of(1000));
            Account b = bank.openAccount("Omar El Atty", "omar@example.com", "01001234567",
                    AccountType.CHECKING, Money.parse("512.34"));
            bank.transfer(a.number(), b.number(), Money.parse("99.99"), "Test transfer");

            Check.that("accounts.csv was written", Files.exists(dir.resolve("accounts.csv")));
            Check.that("transactions.csv was written",
                    Files.exists(dir.resolve("transactions.csv")));
            Check.that("no temporary file was left behind",
                    !Files.exists(dir.resolve("accounts.csv.tmp")));

            BankService reopened = new BankService(new FileBankRepository(dir));
            List<Account> loaded = reopened.allAccounts().stream()
                    .sorted(Comparator.comparingLong(Account::number)).toList();

            Check.equal("both accounts came back", 2, loaded.size());
            Check.equal("a name containing a comma survives the round trip",
                    "Fouad, Nadia", loaded.get(0).holderName());
            Check.equal("an international phone number survives",
                    "+201009998877", loaded.get(0).phone());
            Check.equal("the account type survives",
                    AccountType.SAVINGS, loaded.get(0).type());
            Check.equal("the sender's balance survives to the cent",
                    "900.01", loaded.get(0).balance().toString());
            Check.equal("the receiver's balance survives to the cent",
                    "612.33", loaded.get(1).balance().toString());
            Check.equal("every ledger entry came back", 4, reopened.history().size());
        } catch (IOException e) {
            Check.that("could not create a temporary directory: " + e.getMessage(), false);
        } finally {
            deleteTree(dir);
        }
    }

    private static void corruption() {
        Check.suite("A damaged data file");
        Path dir = null;
        try {
            dir = Files.createTempDirectory("delta-bank-broken");
            Files.writeString(dir.resolve("accounts.csv"),
                    "accountNumber,holderName,email,phone,type,status,balance,openedOn,closedOn\n"
                    + "1000000001,Omar,omar@example.com\n",
                    StandardCharsets.UTF_8);
            Path finalDir = dir;
            Check.throwsUp("a row with the wrong number of columns is reported, not "
                            + "silently half-loaded",
                    DataStoreException.class,
                    () -> new BankService(new FileBankRepository(finalDir)));
        } catch (IOException e) {
            Check.that("could not create a temporary directory: " + e.getMessage(), false);
        } finally {
            deleteTree(dir);
        }
    }

    private static void deleteTree(Path dir) {
        if (dir == null) {
            return;
        }
        try (var walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                    // A leftover temp file is not worth failing the suite over.
                }
            });
        } catch (IOException ignored) {
            // Same.
        }
    }
}
