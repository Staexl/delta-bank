package com.delta.bank.store;

import com.delta.bank.model.Account;
import com.delta.bank.model.Transaction;
import com.delta.bank.model.User;

import java.util.Collection;
import java.util.List;

/**
 * Where the bank's state lives.
 *
 * <p>The service layer talks only to this interface, so the file-backed implementation can be
 * swapped for an in-memory one in tests — or for a real database later — without touching a
 * single business rule.</p>
 */
public interface BankRepository {

    List<Account> loadAccounts();

    void saveAccounts(Collection<Account> accounts);

    List<Transaction> loadTransactions();

    void appendTransactions(List<Transaction> transactions);

    List<User> loadUsers();

    void saveUsers(Collection<User> users);

    /** Human-readable description of where the data is kept, shown in the UI. */
    String describeLocation();
}
