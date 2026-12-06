package com.delta.bank.service;

import com.delta.bank.model.Account;
import com.delta.bank.model.AccountType;
import com.delta.bank.model.Money;

import java.time.Clock;
import java.time.Duration;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Fills an empty bank with a plausible branch: twelve customers and about four months of
 * activity, so the dashboard, the ledger and the interest screen all have something real to
 * show the first time they are opened.
 *
 * <p>Everything goes in through the ordinary {@link BankService} methods — the same
 * validation, the same overdraft rules, the same ledger writes a teller would trigger. That
 * means the seeded data cannot contain a state the application could not have reached on its
 * own, and running the seeder is itself a test of the rules.</p>
 *
 * <p>History is backdated by moving the service's clock rather than by writing timestamps
 * directly, which is why the ledger is spread over weeks instead of all landing in the same
 * second.</p>
 */
public final class DemoData {

    /** Deterministic, so the sample bank looks the same every time it is generated. */
    private static final long SEED = 20260803L;

    private DemoData() {
    }

    private record Customer(String name, String email, String phone,
                            AccountType type, String opening) {
    }

    private static final List<Customer> CUSTOMERS = List.of(
            new Customer("Omar El Atty", "omar.elatty@example.com", "+201001234567",
                    AccountType.CHECKING, "4820.75"),
            new Customer("Nadia Fouad", "n.fouad@aucegypt.edu", "01099887766",
                    AccountType.SAVINGS, "12400.00"),
            new Customer("Karim Mansour", "karim.mansour@example.com", "01233445566",
                    AccountType.CHECKING, "980.20"),
            new Customer("Yasmine Adel", "yasmine.adel@example.com", "+201555667788",
                    AccountType.SAVINGS, "31250.00"),
            new Customer("Hossam Nabil", "h.nabil@example.com", "01011223344",
                    AccountType.CHECKING, "215.00"),
            new Customer("Mariam Saad", "mariam.saad@example.com", "01277889900",
                    AccountType.SAVINGS, "7640.50"),
            new Customer("Anne-Marie O'Brien", "am.obrien@example.co.uk", "+447700900123",
                    AccountType.CHECKING, "3115.40"),
            new Customer("Tarek Zaki", "tarek.zaki@example.com", "01066554433",
                    AccountType.SAVINGS, "18900.00"),
            new Customer("Salma Hegazy", "salma.hegazy@example.com", "01122334455",
                    AccountType.CHECKING, "642.30"),
            new Customer("Youssef Barakat", "y.barakat@example.com", "+201223334444",
                    AccountType.SAVINGS, "5280.00"),
            new Customer("Dina Shafik", "dina.shafik@example.com", "01555443322",
                    AccountType.CHECKING, "1730.90"),
            new Customer("Hazem Lotfy", "hazem.lotfy@example.com", "01099001122",
                    AccountType.CHECKING, "88.00"));

    private static final String[] CREDIT_NOTES = {
            "Salary", "Cheque deposit", "Cash deposit", "Refund", "Counter deposit",
            "Freelance invoice", "Dividend"};
    private static final String[] DEBIT_NOTES = {
            "ATM withdrawal", "Counter withdrawal", "Card settlement", "Utility bill",
            "Rent", "School fees", "Insurance premium"};
    private static final String[] TRANSFER_NOTES = {
            "Rent", "Shared bill", "Invoice 2043", "Family transfer", "Deposit refund"};

    /**
     * Seeds the bank. Does nothing if it already holds accounts, so this is safe to call on
     * every launch.
     *
     * @return the number of accounts created, or {@code 0} if the bank was not empty
     */
    public static int seed(BankService bank) {
        if (!bank.allAccounts().isEmpty()) {
            return 0;
        }

        Clock realClock = Clock.systemDefaultZone();
        ZoneId zone = ZoneId.systemDefault();
        Random random = new Random(SEED);

        // Open the accounts about 16 weeks ago, then walk forward to today.
        java.time.Instant start = realClock.instant().minus(Duration.ofDays(112));

        try {
            bank.useClock(Clock.fixed(start, zone));
            List<Account> opened = new ArrayList<>();
            for (Customer c : CUSTOMERS) {
                bank.useClock(Clock.fixed(start.plus(Duration.ofHours(random.nextInt(72))), zone));
                opened.add(bank.openAccount(c.name(), c.email(), c.phone(), c.type(),
                        Money.parse(c.opening())));
            }

            // Roughly two movements a day for sixteen weeks.
            for (int day = 4; day <= 112; day++) {
                for (int n = 0; n < 2; n++) {
                    java.time.Instant when = start.plus(Duration.ofDays(day))
                            .plus(Duration.ofMinutes(random.nextInt(9 * 60) + 9 * 60));
                    if (when.isAfter(realClock.instant())) {
                        continue;
                    }
                    bank.useClock(Clock.fixed(when, zone));
                    move(bank, opened, random);
                }

                // Post interest once a month, on the day it falls due.
                if (day % 30 == 0) {
                    bank.useClock(Clock.fixed(start.plus(Duration.ofDays(day))
                            .plus(Duration.ofHours(2)), zone));
                    try {
                        bank.applyMonthlyInterest();
                    } catch (BankException alreadyPosted) {
                        // Two runs can land in the same calendar month; the second is refused
                        // by exactly the rule that protects a real month-end run.
                    }
                }
            }

            // One customer closed their account a fortnight ago.
            bank.useClock(Clock.fixed(realClock.instant().minus(Duration.ofDays(14)), zone));
            bank.closeAccount(opened.get(opened.size() - 1).number());

            // Another is frozen pending a query.
            bank.setFrozen(opened.get(4).number(), true);

            // A handful of movements today, so the dashboard's "credited today" is not zero.
            for (int n = 0; n < 5; n++) {
                bank.useClock(Clock.fixed(
                        realClock.instant().minus(Duration.ofMinutes(random.nextInt(400) + 20)),
                        zone));
                move(bank, opened, random);
            }
            return opened.size();
        } finally {
            bank.useClock(realClock);
        }
    }

    /** One randomly chosen deposit, withdrawal or transfer between the seeded accounts. */
    private static void move(BankService bank, List<Account> accounts, Random random) {
        Account account = accounts.get(random.nextInt(accounts.size()));
        if (!account.isActive()) {
            return;
        }
        int roll = random.nextInt(10);
        try {
            if (roll < 4) {
                bank.deposit(account.number(), amount(random, 80, 3200),
                        CREDIT_NOTES[random.nextInt(CREDIT_NOTES.length)]);
            } else if (roll < 8) {
                Money wanted = amount(random, 40, 1400);
                if (wanted.greaterThan(account.availableToWithdraw())) {
                    return;                       // the overdraft rule, doing its job
                }
                bank.withdraw(account.number(), wanted,
                        DEBIT_NOTES[random.nextInt(DEBIT_NOTES.length)]);
            } else {
                Account other = accounts.get(random.nextInt(accounts.size()));
                if (other.number() == account.number() || !other.isActive()) {
                    return;
                }
                Money wanted = amount(random, 100, 1800);
                if (wanted.greaterThan(account.availableToWithdraw())) {
                    return;
                }
                bank.transfer(account.number(), other.number(), wanted,
                        TRANSFER_NOTES[random.nextInt(TRANSFER_NOTES.length)]);
            }
        } catch (BankException refused) {
            // A frozen or newly closed account can be picked; letting the service refuse it is
            // the point, and skipping the movement keeps the seed data honest.
        }
    }

    /** A round-ish amount between two bounds, with cents about half the time. */
    private static Money amount(Random random, int low, int high) {
        int whole = low + random.nextInt(high - low);
        int cents = random.nextBoolean() ? 0 : random.nextInt(100);
        return Money.parse(whole + "." + String.format("%02d", cents));
    }
}
