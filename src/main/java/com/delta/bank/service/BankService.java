package com.delta.bank.service;

import com.delta.bank.model.Account;
import com.delta.bank.model.AccountStatus;
import com.delta.bank.model.AccountType;
import com.delta.bank.model.Money;
import com.delta.bank.model.Transaction;
import com.delta.bank.model.TransactionType;
import com.delta.bank.store.BankRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Every banking rule in the application.
 *
 * <p>This is the layer the original project never had. There, each screen was an island: the
 * "Add account" form built a {@code pacc} and threw it away, and the deposit, withdraw,
 * transfer, search, close and interest buttons were all empty {@code // TODO} handlers. Here
 * the screens hold no logic at all — they read fields, call a method here, and render what
 * comes back.</p>
 *
 * <p>State is held in memory and written through to the repository on every change. Methods
 * are {@code synchronized} so a future background job (scheduled interest, say) cannot
 * interleave with a teller's transfer.</p>
 */
public final class BankService {

    /** Account numbers start here, so the first one is 1000000001 — ten digits, like a real one. */
    private static final long FIRST_ACCOUNT_NUMBER = 1_000_000_000L;

    private final BankRepository repository;
    private final Map<Long, Account> accounts = new LinkedHashMap<>();
    private final List<Transaction> ledger = new ArrayList<>();

    /**
     * Every timestamp in this class comes from here rather than {@code LocalDateTime.now()},
     * so the demo seeder can backdate a few months of history and a test can pin "now".
     */
    private java.time.Clock clock = java.time.Clock.systemDefaultZone();

    private long nextAccountNumber;
    private long nextTransactionId;

    public BankService(BankRepository repository) {
        this.repository = repository;
        for (Account account : repository.loadAccounts()) {
            accounts.put(account.number(), account);
        }
        ledger.addAll(repository.loadTransactions());

        // Both counters are derived from the data rather than kept in a separate file, so
        // they survive a restart. The original used a static AtomicInteger that reset to
        // 1000000000 on every launch, handing the same number to different customers.
        nextAccountNumber = accounts.keySet().stream()
                .mapToLong(Long::longValue).max().orElse(FIRST_ACCOUNT_NUMBER) + 1;
        nextTransactionId = ledger.stream()
                .mapToLong(Transaction::id).max().orElse(0L) + 1;
    }

    public String dataLocation() {
        return repository.describeLocation();
    }

    /** Replaces the clock. Used to backdate seeded history; pass a system clock to restore. */
    public synchronized void useClock(java.time.Clock clock) {
        this.clock = java.util.Objects.requireNonNull(clock, "clock");
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    // ------------------------------------------------------------------ queries

    public synchronized List<Account> allAccounts() {
        return new ArrayList<>(accounts.values());
    }

    public synchronized List<Account> activeAccounts() {
        return accounts.values().stream().filter(Account::isActive).toList();
    }

    public synchronized Optional<Account> findAccount(long number) {
        return Optional.ofNullable(accounts.get(number));
    }

    /** Looks up an account and fails loudly if it is missing. */
    public synchronized Account requireAccount(long number, String field) {
        Account account = accounts.get(number);
        if (account == null) {
            throw new BankException("No account numbered " + number + ".", field);
        }
        return account;
    }

    /**
     * Free-text search across number, name, email and phone.
     * An empty query returns everything, which is what the accounts screen wants on open.
     */
    public synchronized List<Account> search(String query) {
        String needle = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        if (needle.isEmpty()) {
            return allAccounts();
        }
        String digits = needle.replaceAll("[^0-9]", "");
        return accounts.values().stream()
                .filter(a -> a.holderName().toLowerCase(Locale.ROOT).contains(needle)
                          || a.email().toLowerCase(Locale.ROOT).contains(needle)
                          || (!digits.isEmpty() && Long.toString(a.number()).contains(digits))
                          || (!digits.isEmpty() && a.phone().replaceAll("[^0-9]", "").contains(digits)))
                .toList();
    }

    /** The whole ledger, newest first. */
    public synchronized List<Transaction> history() {
        List<Transaction> copy = new ArrayList<>(ledger);
        copy.sort(Comparator.comparing(Transaction::at).thenComparingLong(Transaction::id).reversed());
        return copy;
    }

    /** One account's ledger, newest first. */
    public synchronized List<Transaction> history(long accountNumber) {
        return history().stream().filter(t -> t.accountNumber() == accountNumber).toList();
    }

    /** Totals for the dashboard. */
    public synchronized Snapshot snapshot() {
        Money held = Money.ZERO;
        int active = 0;
        int closed = 0;
        for (Account a : accounts.values()) {
            if (a.isActive()) {
                active++;
                held = held.plus(a.balance());
            } else if (a.status() == AccountStatus.CLOSED) {
                closed++;
            }
        }
        LocalDate today = today();
        Money in = Money.ZERO;
        Money out = Money.ZERO;
        for (Transaction t : ledger) {
            if (t.at().toLocalDate().equals(today)) {
                if (t.type().isCredit()) {
                    in = in.plus(t.amount());
                } else {
                    out = out.plus(t.amount());
                }
            }
        }
        return new Snapshot(active, closed, held, in, out, ledger.size());
    }

    /** Headline numbers shown on the dashboard. */
    public record Snapshot(int activeAccounts,
                           int closedAccounts,
                           Money totalHeld,
                           Money creditedToday,
                           Money debitedToday,
                           int ledgerEntries) {
    }

    // ----------------------------------------------------------------- commands

    /**
     * Opens an account. The opening deposit may be zero for a checking account; a savings
     * account must be opened with at least its minimum balance.
     */
    public synchronized Account openAccount(String rawName,
                                            String rawEmail,
                                            String rawPhone,
                                            AccountType type,
                                            Money openingDeposit) {
        String name = Validators.requireName(rawName);
        String email = Validators.requireEmail(rawEmail);
        String phone = Validators.requirePhone(rawPhone);
        if (type == null) {
            throw new BankException("Choose an account type.", "type");
        }
        if (openingDeposit == null || openingDeposit.isNegative()) {
            throw new BankException("The opening deposit cannot be negative.", "opening");
        }
        if (openingDeposit.greaterThan(Validators.MAX_TRANSACTION)) {
            throw new BankException(
                    "An opening deposit cannot exceed " + Validators.MAX_TRANSACTION.withSymbol() + ".",
                    "opening");
        }
        if (openingDeposit.lessThan(type.minimumBalance())) {
            throw new BankException(
                    "A " + type.label() + " account must be opened with at least "
                    + type.minimumBalance().withSymbol() + ".", "opening");
        }

        // A double-clicked submit button used to create two identical accounts. Reject an
        // exact repeat of an account that is still open.
        boolean duplicate = accounts.values().stream().anyMatch(a ->
                a.isActive()
                && a.type() == type
                && a.holderName().equalsIgnoreCase(name)
                && a.email().equals(email)
                && a.phone().equals(phone));
        if (duplicate) {
            throw new BankException(
                    "This customer already has an open " + type.label()
                    + " account with the same contact details.", "name");
        }

        Account account = new Account(nextAccountNumber, name, email, phone, type,
                AccountStatus.ACTIVE, Money.ZERO, today(), null);
        accounts.put(account.number(), account);

        List<Transaction> entries = new ArrayList<>();
        if (openingDeposit.isPositive()) {
            account.credit(openingDeposit);
            entries.add(entry(account, TransactionType.OPENING, openingDeposit, null, "Account opened"));
        }
        try {
            commit(entries);
        } catch (RuntimeException e) {
            accounts.remove(account.number());       // never leave a phantom account in memory
            nextTransactionId -= entries.size();
            throw e;
        }
        nextAccountNumber++;
        return account;
    }

    /** Updates the contact details on an account. The number and type never change. */
    public synchronized Account updateContactDetails(long number,
                                                     String rawName,
                                                     String rawEmail,
                                                     String rawPhone) {
        Account account = requireAccount(number, "account");
        if (account.status() == AccountStatus.CLOSED) {
            throw new BankException("Account " + number + " is closed and cannot be edited.", "account");
        }
        String name = Validators.requireName(rawName);
        String email = Validators.requireEmail(rawEmail);
        String phone = Validators.requirePhone(rawPhone);

        String before = account.holderName();
        account.setHolderName(name);
        account.setEmail(email);
        account.setPhone(phone);
        try {
            repository.saveAccounts(accounts.values());
        } catch (RuntimeException e) {
            account.setHolderName(before);
            throw e;
        }
        return account;
    }

    public synchronized Transaction deposit(long number, Money amount, String description) {
        Account account = requireActiveAccount(number, "account");
        requireSaneAmount(amount);
        account.credit(amount);
        Transaction entry = entry(account, TransactionType.DEPOSIT, amount, null, description);
        commitOrRollback(List.of(entry), account, amount, true);
        return entry;
    }

    /**
     * Withdraws, refusing to overdraw and respecting the account type's minimum balance.
     * The original subtracted unconditionally, so any account could go negative.
     */
    public synchronized Transaction withdraw(long number, Money amount, String description) {
        Account account = requireActiveAccount(number, "account");
        requireSaneAmount(amount);
        requireFunds(account, amount, "amount");
        account.debit(amount);
        Transaction entry = entry(account, TransactionType.WITHDRAWAL, amount, null, description);
        commitOrRollback(List.of(entry), account, amount, false);
        return entry;
    }

    /**
     * Moves money between two accounts. Both sides are validated before either balance moves,
     * and if the write to disk fails both balances are put back — a transfer is never half
     * applied.
     */
    public synchronized List<Transaction> transfer(long fromNumber,
                                                   long toNumber,
                                                   Money amount,
                                                   String description) {
        if (fromNumber == toNumber) {
            throw new BankException("Choose two different accounts.", "to");
        }
        Account from = requireActiveAccount(fromNumber, "from");
        Account to = requireActiveAccount(toNumber, "to");
        requireSaneAmount(amount);
        requireFunds(from, amount, "amount");

        String note = description == null || description.isBlank()
                ? "Transfer" : description.trim();

        from.debit(amount);
        to.credit(amount);
        List<Transaction> entries = List.of(
                entry(from, TransactionType.TRANSFER_OUT, amount, toNumber,
                        note + " to " + to.holderName()),
                entry(to, TransactionType.TRANSFER_IN, amount, fromNumber,
                        note + " from " + from.holderName()));
        try {
            commit(entries);
        } catch (RuntimeException e) {
            from.credit(amount);
            to.debit(amount);
            nextTransactionId -= entries.size();
            throw e;
        }
        return entries;
    }

    /**
     * Closes an account, paying out whatever is left as a final ledger entry so the money is
     * accounted for rather than vanishing.
     */
    public synchronized Optional<Transaction> closeAccount(long number) {
        Account account = requireAccount(number, "account");
        if (account.status() == AccountStatus.CLOSED) {
            throw new BankException("Account " + number + " is already closed.", "account");
        }
        Money payout = account.balance();
        List<Transaction> entries = new ArrayList<>();
        if (payout.isPositive()) {
            account.debit(payout);
            entries.add(entry(account, TransactionType.CLOSING, payout, null,
                    "Balance paid out on closure"));
        }
        account.setStatus(AccountStatus.CLOSED);
        account.setClosedOn(today());
        commit(entries);
        return entries.isEmpty() ? Optional.empty() : Optional.of(entries.get(0));
    }

    /** Freezes or unfreezes an account. A frozen account cannot transact but is not closed. */
    public synchronized void setFrozen(long number, boolean frozen) {
        Account account = requireAccount(number, "account");
        if (account.status() == AccountStatus.CLOSED) {
            throw new BankException("Account " + number + " is closed.", "account");
        }
        account.setStatus(frozen ? AccountStatus.FROZEN : AccountStatus.ACTIVE);
        repository.saveAccounts(accounts.values());
    }

    /**
     * Posts one month of interest to every active, interest-bearing account with a positive
     * balance. Refuses to run twice in the same calendar month, which it detects from the
     * ledger rather than from a flag that could get out of step with it.
     */
    public synchronized InterestRun applyMonthlyInterest() {
        YearMonth thisMonth = YearMonth.from(today());
        boolean alreadyRun = ledger.stream()
                .filter(t -> t.type() == TransactionType.INTEREST)
                .anyMatch(t -> YearMonth.from(t.at()).equals(thisMonth));
        if (alreadyRun) {
            throw new BankException(
                    "Interest has already been posted for " + thisMonth + ".");
        }

        List<Transaction> entries = new ArrayList<>();
        Money total = Money.ZERO;
        for (Account account : accounts.values()) {
            if (!account.isActive() || !account.type().earnsInterest() || !account.balance().isPositive()) {
                continue;
            }
            Money interest = account.balance().times(account.type().monthlyInterestRate());
            if (!interest.isPositive()) {
                continue;   // a balance small enough that a month's interest rounds to zero
            }
            account.credit(interest);
            entries.add(entry(account, TransactionType.INTEREST, interest, null,
                    thisMonth + " interest at " + account.type().annualInterestRate()
                            .multiply(java.math.BigDecimal.valueOf(100))
                            .stripTrailingZeros().toPlainString() + "% p.a."));
            total = total.plus(interest);
        }
        if (entries.isEmpty()) {
            throw new BankException("No account currently qualifies for interest.");
        }
        commit(entries);
        return new InterestRun(entries.size(), total, thisMonth.toString());
    }

    /** What {@link #applyMonthlyInterest()} would pay, without paying it. */
    public synchronized InterestRun previewMonthlyInterest() {
        Money total = Money.ZERO;
        int count = 0;
        for (Account account : accounts.values()) {
            if (!account.isActive() || !account.type().earnsInterest() || !account.balance().isPositive()) {
                continue;
            }
            Money interest = account.balance().times(account.type().monthlyInterestRate());
            if (interest.isPositive()) {
                total = total.plus(interest);
                count++;
            }
        }
        return new InterestRun(count, total, YearMonth.from(today()).toString());
    }

    public record InterestRun(int accountsCredited, Money totalPosted, String period) {
    }

    // ------------------------------------------------------------------ helpers

    private Account requireActiveAccount(long number, String field) {
        Account account = requireAccount(number, field);
        if (account.status() == AccountStatus.CLOSED) {
            throw new BankException("Account " + number + " is closed.", field);
        }
        if (account.status() == AccountStatus.FROZEN) {
            throw new BankException("Account " + number + " is frozen and cannot transact.", field);
        }
        return account;
    }

    private static void requireSaneAmount(Money amount) {
        if (amount == null || !amount.isPositive()) {
            throw new BankException("The amount must be greater than zero.", "amount");
        }
        if (amount.greaterThan(Validators.MAX_TRANSACTION)) {
            throw new BankException(
                    "A single transaction cannot exceed " + Validators.MAX_TRANSACTION.withSymbol() + ".",
                    "amount");
        }
    }

    private static void requireFunds(Account account, Money amount, String field) {
        Money available = account.availableToWithdraw();
        if (amount.greaterThan(available)) {
            String detail = account.type().minimumBalance().isPositive()
                    ? " (balance " + account.balance().withSymbol() + ", of which "
                      + account.type().minimumBalance().withSymbol() + " must stay in a "
                      + account.type().label() + " account)"
                    : " (balance " + account.balance().withSymbol() + ")";
            throw new BankException(
                    "Insufficient funds: at most " + available.withSymbol()
                    + " is available" + detail + ".", field);
        }
    }

    private Transaction entry(Account account,
                              TransactionType type,
                              Money amount,
                              Long counterparty,
                              String description) {
        return new Transaction(nextTransactionId++,
                now(),
                account.number(),
                type,
                amount,
                account.balance(),
                counterparty,
                description == null || description.isBlank() ? type.label() : description.trim());
    }

    /** Persists the account table, then appends the ledger entries that go with it. */
    private void commit(List<Transaction> entries) {
        repository.saveAccounts(accounts.values());
        if (!entries.isEmpty()) {
            repository.appendTransactions(entries);
            ledger.addAll(entries);
        }
    }

    /** Single-account variant that undoes the balance change if the write fails. */
    private void commitOrRollback(List<Transaction> entries,
                                  Account account,
                                  Money amount,
                                  boolean wasCredit) {
        try {
            commit(entries);
        } catch (RuntimeException e) {
            if (wasCredit) {
                account.debit(amount);
            } else {
                account.credit(amount);
            }
            nextTransactionId -= entries.size();
            throw e;
        }
    }
}
