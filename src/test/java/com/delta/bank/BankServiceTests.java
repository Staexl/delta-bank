package com.delta.bank;

import com.delta.bank.model.Account;
import com.delta.bank.model.AccountStatus;
import com.delta.bank.model.AccountType;
import com.delta.bank.model.Money;
import com.delta.bank.model.TransactionType;
import com.delta.bank.service.BankException;
import com.delta.bank.service.BankService;
import com.delta.bank.store.InMemoryBankRepository;

/** The banking rules the original project left as empty {@code // TODO} handlers. */
public final class BankServiceTests {

    private BankServiceTests() {
    }

    private static BankService fresh() {
        return new BankService(new InMemoryBankRepository());
    }

    private static Account checking(BankService bank, String name, long opening) {
        return bank.openAccount(name, name.toLowerCase().replace(" ", ".") + "@example.com",
                "01001234567", AccountType.CHECKING, Money.of(opening));
    }

    public static void run() {
        openingAccounts();
        deposits();
        withdrawals();
        transfers();
        closing();
        interest();
        searching();
        persistence();
    }

    private static void openingAccounts() {
        Check.suite("Opening accounts");
        BankService bank = fresh();

        Account first = checking(bank, "Omar El Atty", 500);
        Check.equal("the first account number is 1000000001", 1_000_000_001L, first.number());
        Check.equal("the opening deposit becomes the balance", "500.00", first.balance().toString());
        Check.equal("opening writes a ledger entry", 1, bank.history().size());
        Check.equal("that entry is an opening deposit",
                TransactionType.OPENING, bank.history().get(0).type());

        Account second = checking(bank, "Nadia Fouad", 0);
        Check.equal("numbers increment", 1_000_000_002L, second.number());
        Check.equal("a zero opening deposit writes no ledger entry", 1, bank.history().size());

        Check.throwsUp("a savings account below its minimum balance is refused",
                BankException.class,
                () -> bank.openAccount("Sara Nabil", "sara@example.com", "01001234567",
                        AccountType.SAVINGS, Money.of(50)));

        Check.throwsUp("an identical duplicate submission is refused",
                BankException.class,
                () -> bank.openAccount("Omar El Atty", "omar.el.atty@example.com",
                        "01001234567", AccountType.CHECKING, Money.of(10)));

        Check.equal("the refused accounts were not created", 2, bank.allAccounts().size());
    }

    private static void deposits() {
        Check.suite("Deposits");
        BankService bank = fresh();
        Account account = checking(bank, "Omar El Atty", 100);

        bank.deposit(account.number(), Money.parse("25.50"), "Counter deposit");
        Check.equal("the balance goes up", "125.50", account.balance().toString());
        Check.equal("the ledger records the balance after the entry",
                "125.50", bank.history().get(0).balanceAfter().toString());

        Check.throwsUp("depositing zero is refused",
                BankException.class, () -> bank.deposit(account.number(), Money.ZERO, ""));

        Check.throwsUp("depositing into an unknown account is refused",
                BankException.class, () -> bank.deposit(999L, Money.of(10), ""));

        bank.setFrozen(account.number(), true);
        Check.throwsUp("depositing into a frozen account is refused",
                BankException.class, () -> bank.deposit(account.number(), Money.of(10), ""));
        bank.setFrozen(account.number(), false);
        Check.equal("none of the refusals changed the balance",
                "125.50", account.balance().toString());
    }

    private static void withdrawals() {
        Check.suite("Withdrawals — no overdraft");
        BankService bank = fresh();
        Account account = checking(bank, "Omar El Atty", 100);

        bank.withdraw(account.number(), Money.of(40), "ATM");
        Check.equal("the balance goes down", "60.00", account.balance().toString());

        Check.throwsUp("withdrawing more than the balance is refused "
                        + "(the original subtracted unconditionally)",
                BankException.class,
                () -> bank.withdraw(account.number(), Money.of(1000), "too much"));
        Check.equal("the refused withdrawal left the balance alone",
                "60.00", account.balance().toString());

        Check.equal("exactly the balance may be withdrawn from a checking account",
                "0.00", bank.withdraw(account.number(), Money.of(60), "empty it")
                            .balanceAfter().toString());

        Account savings = bank.openAccount("Nadia Fouad", "nadia@example.com", "01009998877",
                AccountType.SAVINGS, Money.of(300));
        Check.equal("a savings account must keep its 100.00 minimum",
                "200.00", savings.availableToWithdraw().toString());
        Check.throwsUp("a withdrawal that would breach the minimum is refused",
                BankException.class,
                () -> bank.withdraw(savings.number(), Money.of(250), "too deep"));
        Check.equal("that refusal left the balance alone", "300.00", savings.balance().toString());
    }

    private static void transfers() {
        Check.suite("Transfers");
        BankService bank = fresh();
        Account from = checking(bank, "Omar El Atty", 500);
        Account to = checking(bank, "Nadia Fouad", 50);

        bank.transfer(from.number(), to.number(), Money.parse("125.25"), "Rent");
        Check.equal("the sender is debited", "374.75", from.balance().toString());
        Check.equal("the receiver is credited", "175.25", to.balance().toString());
        Check.equal("a transfer writes two ledger entries, one per side",
                2L, bank.history().stream()
                       .filter(t -> t.type() == TransactionType.TRANSFER_OUT
                                 || t.type() == TransactionType.TRANSFER_IN)
                       .count());
        Check.equal("the outgoing entry names the other account",
                to.number(), bank.history(from.number()).get(0).counterparty());

        Check.throwsUp("transferring to the same account is refused",
                BankException.class,
                () -> bank.transfer(from.number(), from.number(), Money.of(10), ""));

        Check.throwsUp("transferring more than the sender has is refused",
                BankException.class,
                () -> bank.transfer(from.number(), to.number(), Money.of(100000), ""));
        Check.equal("the refused transfer moved nothing on the sender",
                "374.75", from.balance().toString());
        Check.equal("the refused transfer moved nothing on the receiver",
                "175.25", to.balance().toString());

        Check.throwsUp("transferring to an unknown account is refused",
                BankException.class,
                () -> bank.transfer(from.number(), 42L, Money.of(10), ""));

        Money combined = from.balance().plus(to.balance());
        Check.equal("no money was created or destroyed across all of it",
                "550.00", combined.toString());
    }

    private static void closing() {
        Check.suite("Closing accounts");
        BankService bank = fresh();
        Account account = checking(bank, "Omar El Atty", 250);

        var payout = bank.closeAccount(account.number());
        Check.that("the remaining balance is paid out", payout.isPresent());
        Check.equal("the payout is the whole balance", "250.00", payout.get().amount().toString());
        Check.equal("the account is emptied", "0.00", account.balance().toString());
        Check.equal("the account is marked closed", AccountStatus.CLOSED, account.status());
        Check.that("the closing date is recorded", account.closedOn() != null);

        Check.throwsUp("a closed account cannot transact",
                BankException.class, () -> bank.deposit(account.number(), Money.of(10), ""));
        Check.throwsUp("a closed account cannot be closed twice",
                BankException.class, () -> bank.closeAccount(account.number()));
        Check.throwsUp("a closed account cannot be edited",
                BankException.class,
                () -> bank.updateContactDetails(account.number(), "New Name",
                        "new@example.com", "01001234567"));
    }

    private static void interest() {
        Check.suite("Interest — the original's '//add interest function please!!!!'");
        BankService bank = fresh();

        Account savings = bank.openAccount("Nadia Fouad", "nadia@example.com", "01009998877",
                AccountType.SAVINGS, Money.of(1200));
        Account current = checking(bank, "Omar El Atty", 1200);

        BankService.InterestRun preview = bank.previewMonthlyInterest();
        Check.equal("only the savings account qualifies", 1, preview.accountsCredited());
        Check.equal("3.5% a year on 1,200.00 is 3.50 a month",
                "3.50", preview.totalPosted().toString());

        BankService.InterestRun run = bank.applyMonthlyInterest();
        Check.equal("the posted total matches the preview",
                preview.totalPosted().toString(), run.totalPosted().toString());
        Check.equal("the savings balance grows", "1203.50", savings.balance().toString());
        Check.equal("the checking balance does not", "1200.00", current.balance().toString());
        Check.that("the credit is in the ledger",
                bank.history(savings.number()).stream()
                    .anyMatch(t -> t.type() == TransactionType.INTEREST));

        Check.throwsUp("interest cannot be posted twice in one month",
                BankException.class, bank::applyMonthlyInterest);
    }

    private static void searching() {
        Check.suite("Search");
        BankService bank = fresh();
        Account omar = checking(bank, "Omar El Atty", 10);
        checking(bank, "Nadia Fouad", 10);

        Check.equal("an empty query returns everything", 2, bank.search("").size());
        Check.equal("a partial name matches, case-insensitively", 1, bank.search("omar").size());
        Check.equal("an account number matches",
                1, bank.search(Long.toString(omar.number())).size());
        Check.equal("an email fragment matches", 1, bank.search("nadia.fouad@").size());
        Check.equal("a phone number matches both holders", 2, bank.search("01001234567").size());
        Check.equal("nonsense matches nothing", 0, bank.search("zzzzz").size());
    }

    private static void persistence() {
        Check.suite("Restarting the application");
        InMemoryBankRepository store = new InMemoryBankRepository();

        BankService first = new BankService(store);
        Account account = first.openAccount("Omar El Atty", "omar@example.com", "01001234567",
                AccountType.CHECKING, Money.of(400));
        first.withdraw(account.number(), Money.of(150), "ATM");

        BankService second = new BankService(store);
        Check.equal("accounts survive a restart", 1, second.allAccounts().size());
        Check.equal("balances survive a restart",
                "250.00", second.requireAccount(account.number(), null).balance().toString());
        Check.equal("the ledger survives a restart", 2, second.history().size());

        Account next = second.openAccount("Nadia Fouad", "nadia@example.com", "01009998877",
                AccountType.CHECKING, Money.of(10));
        Check.equal("account numbers carry on rather than restarting at the base "
                        + "(the original's static counter reset every launch)",
                account.number() + 1, next.number());
    }
}
