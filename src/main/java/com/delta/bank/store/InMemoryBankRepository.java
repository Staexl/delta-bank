package com.delta.bank.store;

import com.delta.bank.model.Account;
import com.delta.bank.model.Transaction;
import com.delta.bank.model.User;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** A repository that keeps everything in RAM. Used by the test suite. */
public final class InMemoryBankRepository implements BankRepository {

    private final List<Account> accounts = new ArrayList<>();
    private final List<Transaction> transactions = new ArrayList<>();
    private final List<User> users = new ArrayList<>();

    @Override
    public List<Account> loadAccounts() {
        return new ArrayList<>(accounts);
    }

    @Override
    public void saveAccounts(Collection<Account> updated) {
        accounts.clear();
        accounts.addAll(updated);
    }

    @Override
    public List<Transaction> loadTransactions() {
        return new ArrayList<>(transactions);
    }

    @Override
    public void appendTransactions(List<Transaction> appended) {
        transactions.addAll(appended);
    }

    @Override
    public List<User> loadUsers() {
        return new ArrayList<>(users);
    }

    @Override
    public void saveUsers(Collection<User> updated) {
        users.clear();
        users.addAll(updated);
    }

    @Override
    public String describeLocation() {
        return "in memory (nothing is saved)";
    }
}
