package com.delta.bank.model;

import java.time.LocalDate;
import java.util.Objects;

/**
 * A customer account.
 *
 * <p>The balance is deliberately not writable from outside this package's callers in an
 * ad-hoc way: {@link #credit(Money)} and {@link #debit(Money)} are the only mutators, they
 * reject non-positive amounts, and {@code debit} refuses to push the balance below zero. In
 * the original project {@code withdraw()} was {@code balance = balance - par} with no check
 * at all, so any account could be driven negative.</p>
 */
public final class Account {

    private final long number;
    private final AccountType type;
    private final LocalDate openedOn;

    private String holderName;
    private String email;
    private String phone;
    private AccountStatus status;
    private Money balance;
    private LocalDate closedOn;

    public Account(long number,
                   String holderName,
                   String email,
                   String phone,
                   AccountType type,
                   AccountStatus status,
                   Money balance,
                   LocalDate openedOn,
                   LocalDate closedOn) {
        this.number = number;
        this.holderName = Objects.requireNonNull(holderName, "holderName");
        this.email = Objects.requireNonNull(email, "email");
        this.phone = Objects.requireNonNull(phone, "phone");
        this.type = Objects.requireNonNull(type, "type");
        this.status = Objects.requireNonNull(status, "status");
        this.balance = Objects.requireNonNull(balance, "balance");
        this.openedOn = Objects.requireNonNull(openedOn, "openedOn");
        this.closedOn = closedOn;
    }

    public long number() {
        return number;
    }

    /** The account number as customers see it: {@code 1000 0000 01}. */
    public String formattedNumber() {
        String digits = Long.toString(number);
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < digits.length(); i++) {
            if (i > 0 && i % 4 == 0) {
                out.append(' ');
            }
            out.append(digits.charAt(i));
        }
        return out.toString();
    }

    public String holderName() {
        return holderName;
    }

    public void setHolderName(String holderName) {
        this.holderName = Objects.requireNonNull(holderName, "holderName");
    }

    public String email() {
        return email;
    }

    public void setEmail(String email) {
        this.email = Objects.requireNonNull(email, "email");
    }

    public String phone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = Objects.requireNonNull(phone, "phone");
    }

    public AccountType type() {
        return type;
    }

    public AccountStatus status() {
        return status;
    }

    public void setStatus(AccountStatus status) {
        this.status = Objects.requireNonNull(status, "status");
    }

    public boolean isActive() {
        return status == AccountStatus.ACTIVE;
    }

    public Money balance() {
        return balance;
    }

    public LocalDate openedOn() {
        return openedOn;
    }

    public LocalDate closedOn() {
        return closedOn;
    }

    public void setClosedOn(LocalDate closedOn) {
        this.closedOn = closedOn;
    }

    /** Adds to the balance. Rejects zero and negative amounts. */
    public void credit(Money amount) {
        if (!amount.isPositive()) {
            throw new IllegalArgumentException("credit amount must be positive");
        }
        balance = balance.plus(amount);
    }

    /**
     * Removes from the balance.
     *
     * @throws IllegalArgumentException if the amount is not positive
     * @throws IllegalStateException    if the balance would go negative — the caller is
     *                                  expected to have checked available funds first, so
     *                                  reaching this is a programming error, not user error
     */
    public void debit(Money amount) {
        if (!amount.isPositive()) {
            throw new IllegalArgumentException("debit amount must be positive");
        }
        Money next = balance.minus(amount);
        if (next.isNegative()) {
            throw new IllegalStateException("debit would overdraw account " + number);
        }
        balance = next;
    }

    /** The amount that may be withdrawn right now, respecting the type's minimum balance. */
    public Money availableToWithdraw() {
        Money available = balance.minus(type.minimumBalance());
        return available.isNegative() ? Money.ZERO : available;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Account other && number == other.number;
    }

    @Override
    public int hashCode() {
        return Long.hashCode(number);
    }

    @Override
    public String toString() {
        return number + " " + holderName + " (" + type.label() + ", " + balance.withSymbol() + ")";
    }
}
