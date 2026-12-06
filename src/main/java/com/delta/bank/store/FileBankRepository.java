package com.delta.bank.store;

import com.delta.bank.model.Account;
import com.delta.bank.model.AccountStatus;
import com.delta.bank.model.AccountType;
import com.delta.bank.model.Money;
import com.delta.bank.model.Transaction;
import com.delta.bank.model.TransactionType;
import com.delta.bank.model.User;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collection;
import java.util.List;

/**
 * Stores the bank in three CSV files under a data directory.
 *
 * <p>Writes go to a sibling {@code .tmp} file which is then moved over the real one, so an
 * interrupted save can never leave a half-written accounts file behind. The original project
 * kept nothing at all — every account existed only until the window closed.</p>
 */
public final class FileBankRepository implements BankRepository {

    private static final String ACCOUNTS_HEADER =
            "accountNumber,holderName,email,phone,type,status,balance,openedOn,closedOn";
    private static final String TRANSACTIONS_HEADER =
            "id,at,accountNumber,type,amount,balanceAfter,counterparty,description";
    private static final String USERS_HEADER =
            "username,role,iterations,salt,hash,failedAttempts,lockedUntil";

    private final Path directory;
    private final Path accountsFile;
    private final Path transactionsFile;
    private final Path usersFile;

    public FileBankRepository(Path directory) {
        this.directory = directory;
        this.accountsFile = directory.resolve("accounts.csv");
        this.transactionsFile = directory.resolve("transactions.csv");
        this.usersFile = directory.resolve("users.csv");
        try {
            Files.createDirectories(directory);
        } catch (IOException e) {
            throw new DataStoreException("Could not create the data folder at " + directory, e);
        }
    }

    /** The default location: a {@code data} folder beside the application. */
    public static FileBankRepository defaultLocation() {
        String override = System.getProperty("delta.data.dir");
        Path dir = override != null ? Path.of(override) : Path.of(System.getProperty("user.dir"), "data");
        return new FileBankRepository(dir);
    }

    @Override
    public String describeLocation() {
        return directory.toAbsolutePath().toString();
    }

    // ---------------------------------------------------------------- accounts

    @Override
    public List<Account> loadAccounts() {
        List<Account> accounts = new ArrayList<>();
        for (List<String> row : readRows(accountsFile, 9)) {
            accounts.add(new Account(
                    Long.parseLong(row.get(0)),
                    row.get(1),
                    row.get(2),
                    row.get(3),
                    AccountType.valueOf(row.get(4)),
                    AccountStatus.valueOf(row.get(5)),
                    Money.of(new java.math.BigDecimal(row.get(6))),
                    LocalDate.parse(row.get(7)),
                    row.get(8).isEmpty() ? null : LocalDate.parse(row.get(8))));
        }
        return accounts;
    }

    @Override
    public void saveAccounts(Collection<Account> accounts) {
        List<String> lines = new ArrayList<>();
        lines.add(ACCOUNTS_HEADER);
        for (Account a : accounts) {
            lines.add(Csv.encodeRow(
                    a.number(),
                    a.holderName(),
                    a.email(),
                    a.phone(),
                    a.type().name(),
                    a.status().name(),
                    a.balance().toString(),
                    a.openedOn(),
                    a.closedOn() == null ? "" : a.closedOn()));
        }
        writeAtomically(accountsFile, lines);
    }

    // ------------------------------------------------------------ transactions

    @Override
    public List<Transaction> loadTransactions() {
        List<Transaction> transactions = new ArrayList<>();
        for (List<String> row : readRows(transactionsFile, 8)) {
            String counterparty = row.get(6);
            transactions.add(new Transaction(
                    Long.parseLong(row.get(0)),
                    LocalDateTime.parse(row.get(1)),
                    Long.parseLong(row.get(2)),
                    TransactionType.valueOf(row.get(3)),
                    Money.of(new java.math.BigDecimal(row.get(4))),
                    Money.of(new java.math.BigDecimal(row.get(5))),
                    counterparty.isEmpty() ? null : Long.parseLong(counterparty),
                    row.get(7)));
        }
        return transactions;
    }

    @Override
    public void appendTransactions(List<Transaction> transactions) {
        if (transactions.isEmpty()) {
            return;
        }
        List<String> lines = new ArrayList<>();
        if (!Files.exists(transactionsFile)) {
            lines.add(TRANSACTIONS_HEADER);
        }
        for (Transaction t : transactions) {
            lines.add(Csv.encodeRow(
                    t.id(),
                    t.at(),
                    t.accountNumber(),
                    t.type().name(),
                    t.amount().toString(),
                    t.balanceAfter().toString(),
                    t.counterparty() == null ? "" : t.counterparty(),
                    t.description()));
        }
        try {
            Files.write(transactionsFile,
                    lines,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new DataStoreException("Could not append to " + transactionsFile, e);
        }
    }

    // ------------------------------------------------------------------- users

    @Override
    public List<User> loadUsers() {
        List<User> users = new ArrayList<>();
        Base64.Decoder decoder = Base64.getDecoder();
        for (List<String> row : readRows(usersFile, 7)) {
            String lockedUntil = row.get(6);
            users.add(new User(
                    row.get(0),
                    row.get(1),
                    Integer.parseInt(row.get(2)),
                    decoder.decode(row.get(3)),
                    decoder.decode(row.get(4)),
                    Integer.parseInt(row.get(5)),
                    lockedUntil.isEmpty() ? null : Instant.parse(lockedUntil)));
        }
        return users;
    }

    @Override
    public void saveUsers(Collection<User> users) {
        Base64.Encoder encoder = Base64.getEncoder();
        List<String> lines = new ArrayList<>();
        lines.add(USERS_HEADER);
        for (User u : users) {
            lines.add(Csv.encodeRow(
                    u.username(),
                    u.role(),
                    u.iterations(),
                    encoder.encodeToString(u.salt()),
                    encoder.encodeToString(u.hash()),
                    u.failedAttempts(),
                    u.lockedUntil() == null ? "" : u.lockedUntil()));
        }
        writeAtomically(usersFile, lines);
    }

    // ------------------------------------------------------------------ shared

    /** Reads a file, skips the header, and rejects rows with the wrong shape. */
    private List<List<String>> readRows(Path file, int expectedColumns) {
        if (!Files.exists(file)) {
            return List.of();
        }
        List<String> lines;
        try {
            lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new DataStoreException("Could not read " + file, e);
        }

        List<List<String>> rows = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) {   // line 0 is the header
            String line = lines.get(i);
            if (line.isBlank()) {
                continue;
            }
            List<String> row = Csv.decodeRow(line);
            if (row.size() != expectedColumns) {
                throw new DataStoreException(
                        file.getFileName() + " line " + (i + 1) + " has " + row.size()
                        + " columns, expected " + expectedColumns);
            }
            rows.add(row);
        }
        return rows;
    }

    /** Writes via a temporary file so a crash mid-write cannot corrupt the real one. */
    private void writeAtomically(Path target, List<String> lines) {
        Path temp = target.resolveSibling(target.getFileName() + ".tmp");
        try {
            Files.write(temp, lines, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING,
                    StandardOpenOption.WRITE);
            try {
                Files.move(temp, target,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException e) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new DataStoreException("Could not write " + target, e);
        }
    }
}
