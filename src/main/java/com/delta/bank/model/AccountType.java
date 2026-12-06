package com.delta.bank.model;

import java.math.BigDecimal;

/**
 * The kinds of account the bank offers.
 *
 * <p>The original project had a combo box with the values {@code "Currrent"}, {@code "Saving"}
 * and a blank entry, none of which were ever read. Encoding the choice as an enum means the
 * rules that depend on it (interest, minimum balance) live next to the choice itself and
 * cannot drift apart.</p>
 */
public enum AccountType {

    CHECKING("Checking", new BigDecimal("0.0000"), Money.ZERO),
    SAVINGS("Savings", new BigDecimal("0.0350"), Money.of(100));

    private final String label;
    private final BigDecimal annualInterestRate;
    private final Money minimumBalance;

    AccountType(String label, BigDecimal annualInterestRate, Money minimumBalance) {
        this.label = label;
        this.annualInterestRate = annualInterestRate;
        this.minimumBalance = minimumBalance;
    }

    public String label() {
        return label;
    }

    /** Annual rate as a fraction, e.g. {@code 0.0350} for 3.5%. */
    public BigDecimal annualInterestRate() {
        return annualInterestRate;
    }

    /** Monthly rate, used when interest is posted. */
    public BigDecimal monthlyInterestRate() {
        return annualInterestRate.divide(BigDecimal.valueOf(12), 10, java.math.RoundingMode.HALF_EVEN);
    }

    public boolean earnsInterest() {
        return annualInterestRate.signum() > 0;
    }

    /** The balance a withdrawal may not take the account below. */
    public Money minimumBalance() {
        return minimumBalance;
    }

    @Override
    public String toString() {
        return label;
    }
}
