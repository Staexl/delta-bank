package com.delta.bank;

import com.delta.bank.model.Account;
import com.delta.bank.model.AccountStatus;
import com.delta.bank.model.Money;
import com.delta.bank.model.Transaction;
import com.delta.bank.service.BankService;
import com.delta.bank.service.DemoData;
import com.delta.bank.store.InMemoryBankRepository;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The sample branch.
 *
 * <p>Worth testing rather than eyeballing, because the seeder drives every rule in the
 * service: if it can produce a state the rules forbid — an overdrawn account, a balance that
 * disagrees with its own ledger — the rules have a hole in them.</p>
 */
public final class DemoDataTests {

    private DemoDataTests() {
    }

    public static void run() {
        Check.suite("Sample data");

        BankService bank = new BankService(new InMemoryBankRepository());
        int created = DemoData.seed(bank);

        Check.equal("twelve accounts are opened", 12, created);
        Check.that("the ledger is substantial, not a handful of rows",
                bank.history().size() > 100);
        Check.equal("seeding a bank that already has accounts does nothing",
                0, DemoData.seed(bank));
        Check.equal("and does not add more accounts", 12, bank.allAccounts().size());

        Check.that("one account is closed",
                bank.allAccounts().stream().anyMatch(a -> a.status() == AccountStatus.CLOSED));
        Check.that("one account is frozen",
                bank.allAccounts().stream().anyMatch(a -> a.status() == AccountStatus.FROZEN));
        Check.that("interest has been posted at least once",
                bank.history().stream().anyMatch(
                        t -> t.type() == com.delta.bank.model.TransactionType.INTEREST));

        Check.that("no account is overdrawn",
                bank.allAccounts().stream().noneMatch(a -> a.balance().isNegative()));

        Check.that("savings accounts respect their minimum balance",
                bank.allAccounts().stream()
                    .filter(a -> a.status() == AccountStatus.ACTIVE)
                    .noneMatch(a -> a.balance().lessThan(a.type().minimumBalance())));

        Check.suite("Sample data — backdating");

        List<Transaction> history = bank.history();
        LocalDate newest = history.get(0).at().toLocalDate();
        LocalDate oldest = history.get(history.size() - 1).at().toLocalDate();
        Check.that("history is spread over months, not written all in one instant",
                oldest.plusDays(60).isBefore(newest));
        Check.that("nothing is dated in the future",
                !newest.isAfter(LocalDate.now()));
        Check.that("something happened today, so the dashboard's daily totals are not zero",
                history.stream().anyMatch(t -> t.at().toLocalDate().equals(LocalDate.now())));

        Check.that("the clock is handed back afterwards, so new work is stamped with the "
                        + "real time",
                bank.openAccount("Test Person", "test@example.com", "01000000000",
                        com.delta.bank.model.AccountType.CHECKING, Money.of(10))
                    .openedOn().equals(LocalDate.now()));

        Check.suite("Sample data — the ledger reconciles");

        // Replaying every entry must land exactly on the stored balance. This is the check
        // that would catch a rounding bug, a missed ledger write, or a half-applied transfer.
        Map<Long, Money> replayed = new HashMap<>();
        for (Account account : bank.allAccounts()) {
            replayed.put(account.number(), Money.ZERO);
        }
        List<Transaction> chronological = bank.history().reversed();
        for (Transaction t : chronological) {
            replayed.computeIfPresent(t.accountNumber(),
                    (number, running) -> running.plus(t.signedAmount()));
        }

        int mismatches = 0;
        for (Account account : bank.allAccounts()) {
            if (!replayed.get(account.number()).equals(account.balance())) {
                mismatches++;
                System.out.println("      account " + account.number()
                        + " stored " + account.balance()
                        + " but the ledger replays to " + replayed.get(account.number()));
            }
        }
        Check.equal("every stored balance equals the sum of its own ledger entries",
                0, mismatches);
    }
}
