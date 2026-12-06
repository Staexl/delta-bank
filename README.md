# Delta Bank

A banking terminal in Java and Swing: accounts, deposits, withdrawals, transfers, interest,
and an auditable ledger behind all of it.

This is a rebuild of **`project 103`** â€” the same domain, the same language, the same UI
toolkit, written the way the original was trying to be written. The original is archived, unchanged, at [Staexl/delta-bank-v1](https://github.com/Staexl/delta-bank-v1).

**To see it with data in it:**

```bash
.\demo.cmd
```

That seeds a sample branch â€” twelve customers and about four months of activity â€” into
`data-demo\` and launches. Your real `data\` folder is never touched.

**To start a real, empty bank:**

```bash
.\run.cmd
```

No Maven, no Gradle, no downloaded jars. A JDK 21 or newer on `PATH` is the only requirement.

| Command | What it does |
| --- | --- |
| `.\build.ps1` | Compile |
| `.\build.ps1 test` | Compile and run the 141-check test suite |
| `.\build.ps1 run` (or `.\run.cmd`) | Launch against `data\` |
| `.\build.ps1 demo` (or `.\demo.cmd`) | Launch against `data-demo\`, seeded with a sample branch |
| `.\build.ps1 jar` | Package `build\DeltaBank.jar` |
| `.\build.ps1 shots` | Regenerate `docs\screenshots\` |
| `.\build.ps1 clean` | Delete build output |

Either way, the first launch has no operator, so the login screen becomes a one-time
**Set up this terminal** form. The credential you choose there is salted, hashed and written
to `users.csv` in the data folder. There is no default password â€” including in demo mode.

### The sample branch

Twelve customers across both account types, one frozen and one closed, with roughly two
movements a day for sixteen weeks and three monthly interest runs â€” about 280 ledger entries.

It is seeded through the **ordinary service methods**, the same ones a teller's clicks call:
the same validation, the same overdraft rules, the same ledger writes. So the sample data
cannot contain a state the application could not have reached on its own, and running the
seeder is itself an exercise of the rules. History is backdated by moving the service's clock
rather than by writing timestamps directly, which is why it is spread over months instead of
all landing in the same second.

If you would rather start empty and populate it later, the **Load sample accounts** button on
the Overview and Accounts screens does the same thing. It appears only while the bank holds no
accounts at all, so sample records can never be mixed into real ones.

---

## What was wrong with the original

The original was a NetBeans project of eleven classes: ten `JFrame` forms and one model
class, `pacc`. The forms were built and laid out; almost none of them did anything.

**It was a UI shell with no banking in it.**

| Screen | What its main button actually did |
| --- | --- |
| Add account | Built a `pacc` as a **local variable**, printed it to a label, discarded it |
| Modify account | Built a *brand new* `pacc`, echoed the typed values back, changed nothing |
| Deposit | `// TODO add your handling code here` |
| Withdraw | `// TODO add your handling code here` |
| Transfer | `// TODO add your handling code here` |
| Close account | `// TODO add your handling code here` |
| Search | `// TODO add your handling code here` |
| View accounts | Empty table |
| Transaction history | A `JTable` of four hard-coded rows of `null` |
| Apply interest | `//add interest function please!!!! sad face XD` |

Nothing was ever stored â€” no list, no file, no database. Every account existed only until the
window closed.

### The rest of the defects

1. **It does not compile as configured.** `project.properties` sets
   `javac.compilerargs=--enable-preview` with `javac.source=21`; on any JDK newer than 21 that
   is a hard error: *"invalid source release 21 with --enable-preview"*. (Drop the flag and it
   compiles.)
2. **Hardcoded credentials.** `if (username.equals("admin") && password.equals("admin"))`,
   in plaintext, in the source.
3. **`JPasswordField.getText()`** â€” deprecated since Java 2, and it puts the password into the
   String pool where it lingers until garbage collection.
4. **Every frame was `EXIT_ON_CLOSE`,** so closing any window killed the whole application.
5. **Navigation leaked windows.** Each "Back" ran
   `new mainpage().setVisible(true); setVisible(false);` â€” building a *fresh* destination every
   time and merely hiding the source. Nothing was ever disposed; abandoned frames accumulated
   for the life of the process.
6. **No overdraft check.** `withdraw()` was `balance = balance - par`. Any account could be
   driven negative.
7. **`double` for money.** `0.1 + 0.2` is `0.30000000000000004`; a ledger built on that stops
   reconciling.
8. **A validation branch was missing its `return`.** The "same name/email/phone" check in
   `addacc` showed an error dialog and then fell through and succeeded anyway.
9. **Validation rules that reject real customers.** Names had to match `^[a-zA-Z]+$` â€” so
   "Omar El Atty" was rejected. Email had to end in `gmail.com`, `yahoo.com` or `outlook.com` â€”
   so no company or university address could open an account. Phone had to be exactly eleven
   digits â€” no country code, no other country.
10. **Account numbers collided across runs.** The counter was a
    `static AtomicInteger(1000000000)` that reset to its starting value every launch, so the
    second session handed the same numbers to different customers.
11. **`setDeposit(int)` and `setWithdraw(int)`** wrote `int` parameters into `double` fields;
    both fields were dead code anyway.
12. **Eleven `main` methods,** each installing Nimbus and opening its own window. The project's
    configured entry point was a console demo that printed four fake accounts to stdout.
13. **Colours set inline per form** â€” a purple `(76,0,76)` panel here, red-on-blue labels
    there, a mint `(51,255,204)` button somewhere else. Several combinations fell under the
    WCAG contrast floor.
14. Typos throughout: `dispalyinfoo`, `Invild username/password`, `Veiw Accounts`, `Currrent`,
    `opertion`. A `test` folder with no tests.

---

## What this version does instead

### Architecture

```
com.delta.bank
â”œâ”€â”€ model      Money, Account, Transaction, AccountType, AccountStatus, User
â”œâ”€â”€ store      BankRepository  â”€â”¬â”€ FileBankRepository (CSV, atomic writes)
â”‚                               â””â”€ InMemoryBankRepository (tests)
â”œâ”€â”€ service    BankService, AuthService, Validators, PasswordHasher, DemoData
â”œâ”€â”€ ui         MainWindow, Theme, AppContext
â”‚   â”œâ”€â”€ components  Card, Btn, Inputs, Field, Select, Banner, Pill, Segmented,
â”‚   â”‚               NavButton, StatTile, Mark, Paragraph, Tables
â”‚   â””â”€â”€ screens     Login, Dashboard, Accounts, OpenAccount, Transact, History, Interest
â””â”€â”€ App        the single entry point
```

The dependency arrow points one way: **screens read fields, call one service method, and
render what comes back.** No screen contains a business rule, a `try`/`catch`, or a
`BigDecimal`. The service talks only to the `BankRepository` interface, which is why the whole
rule set is tested against an in-memory store with no files involved.

### Money

`Money` wraps `BigDecimal`, is immutable, always scale 2, and rounds `HALF_EVEN` (banker's
rounding â€” what financial systems use, because always-round-up accumulates a bias). Every
amount in the application goes through it. There is no `double` anywhere near a balance.

### The rules that were missing

- **Withdrawals cannot overdraw**, and a savings account must keep its minimum balance. The
  error says exactly how much *is* available.
- **Transfers are atomic.** Both sides are validated before either balance moves, and if the
  write to disk fails, both balances are put back. A transfer is never half applied.
- **Closing an account pays out the remaining balance** as a `CLOSING` ledger entry, so the
  money is accounted for rather than vanishing.
- **Interest** applies one twelfth of the annual rate to every active, interest-bearing
  account with a positive balance, writes a ledger entry per credit, and refuses to run twice
  in the same calendar month â€” which it detects *from the ledger*, not from a flag that could
  drift out of step with it.
- **Frozen** is a third state between active and closed: cannot transact, but not closed.
- **Every balance change writes a ledger entry** recording the balance *after* it, so a
  statement can be printed without replaying history â€” and a corrupted balance is detectable
  by replaying it anyway.

### Persistence

Three CSV files under `data\`, chosen so the state is inspectable in a text editor:

```
data\accounts.csv       accountNumber,holderName,email,phone,type,status,balance,openedOn,closedOn
data\transactions.csv   id,at,accountNumber,type,amount,balanceAfter,counterparty,description
data\users.csv          username,role,iterations,salt,hash,failedAttempts,lockedUntil
```

Writes go to a sibling `.tmp` file and are then `ATOMIC_MOVE`d over the real one, so an
interrupted save cannot leave a half-written accounts file behind. A row with the wrong number
of columns is reported as an error rather than silently half-loaded. Account numbers and
ledger ids are derived from the data (`max + 1`) rather than kept in a separate counter file,
so they survive a restart and cannot get out of step with the records.

Point it elsewhere with `-Ddelta.data.dir=<path>`.

### Authentication

PBKDF2-HMAC-SHA256, 600,000 iterations (the OWASP 2023 floor), a 16-byte random salt per user,
constant-time comparison. Passwords are handled as `char[]` and wiped after use, never as
`String`. Five failed attempts lock an account for five minutes. An unknown username still
pays the full hashing cost, so it cannot be identified by a faster reply, and the message
never says *which* half was wrong.

Because hashing is deliberately slow, sign-in runs on a `SwingWorker`. Doing it inline in the
button handler â€” as the original did its work â€” would freeze the window on every attempt.

### One window

A single `JFrame` with a `CardLayout`. Screens are constructed once and reused; `onShow()`
refreshes their data when they come to the front. Nothing is leaked and closing the window
closes the application because it *is* the application.

---

## The interface

![Overview](docs/screenshots/02-overview.png)

![Accounts](docs/screenshots/03-accounts.png)

![Transactions](docs/screenshots/05-transact.png)

Every colour, font size and spacing step resolves to a token in `Theme`. Buttons, text fields,
drop-downs, scroll bars, table headers and the segmented control are all painted by hand, so
the application looks the same everywhere and does not inherit the platform's grey bevels.

Design decisions worth naming:

- **Errors appear under the field that caused them,** not in a modal dialog that has to be
  dismissed before you can fix anything. Invalid fields get a red outline *and* a message â€”
  colour alone leaves a colour-blind user with no signal.
- **A status banner replaces `JOptionPane`** for results. It does not steal focus and leaves
  the outcome of the last operation on screen while you carry on.
- **The transact screen previews the account as you type its number** â€” whose it is, its
  status, and what the balance will become â€” so a shortfall is visible before submitting.
- **Only the two irreversible actions** (close an account, post interest) use a confirmation
  dialog, and both state the consequence in the same breath as the question.
- **Focus rings are drawn outside the control,** not as a dotted rectangle inside it, meeting
  the WCAG 2.2 focus-appearance guidance. Body text sits at 6.1:1 contrast, labels at 4.6:1.
- **Money uses tabular figures** so decimal points line up down a column; identifiers such as
  account numbers are left-aligned, because right-aligning them reads as arithmetic.

A few of these were only found by looking. `docs\screenshots\` is generated by
`.\build.ps1 shots`, which seeds a throwaway bank and paints every screen to a PNG â€” that pass
is what caught the truncated ledger columns, a login form that was not vertically centred, and
a brand mark that rendered as a missing-glyph box because the chosen font has no `U+25B3`.

---

## Tests

```bash
.\test.cmd
```

141 checks, no test framework â€” `Check` is a 90-line harness so the suite runs with nothing
but a JDK. Coverage:

| Suite | What it pins down |
| --- | --- |
| Money | Rounding, parsing, `0.10 + 0.20 == 0.30` |
| Validators | The three rules the original got wrong, plus the rejections |
| Opening accounts | Numbering, opening deposits, minimum balances, duplicate submits |
| Deposits / Withdrawals | No overdraft, savings minimum, refusals leave balances untouched |
| Transfers | Both sides move, atomicity, no money created or destroyed |
| Closing | Payout, closed accounts cannot transact or be edited |
| Interest | The amount, who qualifies, refusal to run twice in a month |
| Search | Name, number, email, phone |
| Restart | State survives, and account numbers carry on rather than resetting |
| CSV / Files on disk | Quoting, round trips, a damaged file is reported not half-loaded |
| Password hashing | Verification, per-user salts, wiping |
| Signing in | Lockout, and an explicit check that `admin`/`admin` does not work |
| Sample data | Nothing overdrawn, backdating works, the clock is handed back â€” and **every stored balance equals the sum of its own ledger entries** |

Several are written as regression tests against the original by name, so what changed and why
is visible from the test output.
