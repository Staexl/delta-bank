package com.delta.bank.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.util.Objects;

/**
 * A currency amount.
 *
 * <p>Immutable, always held at scale 2, and never backed by a {@code double}. The original
 * project stored balances as {@code double}, which silently loses cents: {@code 0.1 + 0.2}
 * is {@code 0.30000000000000004}, and after a few thousand transactions a ledger built on
 * that no longer reconciles. Every amount in this application goes through this class.</p>
 */
public final class Money implements Comparable<Money> {

    private static final int SCALE = 2;
    private static final RoundingMode ROUNDING = RoundingMode.HALF_EVEN;
    private static final DecimalFormat GROUPED = new DecimalFormat("#,##0.00");

    /** Everything a user might type around a number that is not part of the number. */
    private static final String NOISE = "[\\s\\u00A0,$]";

    public static final Money ZERO = new Money(BigDecimal.ZERO.setScale(SCALE));

    private final BigDecimal amount;

    private Money(BigDecimal amount) {
        this.amount = amount;
    }

    public static Money of(BigDecimal raw) {
        Objects.requireNonNull(raw, "amount");
        return new Money(raw.setScale(SCALE, ROUNDING));
    }

    public static Money of(long units) {
        return of(BigDecimal.valueOf(units));
    }

    /**
     * Parses user-typed input, tolerating thousands separators, a currency symbol and
     * surrounding whitespace.
     *
     * @throws NumberFormatException if the text is not a number
     */
    public static Money parse(String text) {
        if (text == null) {
            throw new NumberFormatException("no amount given");
        }
        String cleaned = text.replaceAll(NOISE, "");
        if (cleaned.isEmpty()) {
            throw new NumberFormatException("no amount given");
        }
        return of(new BigDecimal(cleaned));
    }

    public BigDecimal toBigDecimal() {
        return amount;
    }

    public Money plus(Money other) {
        return of(amount.add(other.amount));
    }

    public Money minus(Money other) {
        return of(amount.subtract(other.amount));
    }

    /** Multiplies by a rate (e.g. an interest rate) and rounds back to cents. */
    public Money times(BigDecimal rate) {
        return of(amount.multiply(rate));
    }

    public Money negated() {
        return of(amount.negate());
    }

    public boolean isZero() {
        return amount.signum() == 0;
    }

    public boolean isPositive() {
        return amount.signum() > 0;
    }

    public boolean isNegative() {
        return amount.signum() < 0;
    }

    public boolean greaterThan(Money other) {
        return compareTo(other) > 0;
    }

    public boolean lessThan(Money other) {
        return compareTo(other) < 0;
    }

    @Override
    public int compareTo(Money other) {
        return amount.compareTo(other.amount);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Money other && amount.compareTo(other.amount) == 0;
    }

    @Override
    public int hashCode() {
        return amount.hashCode();
    }

    /** Machine form, used for storage: {@code 1234.56}. */
    @Override
    public String toString() {
        return amount.toPlainString();
    }

    /** Human form, used for display: {@code 1,234.56}. */
    public String formatted() {
        synchronized (GROUPED) {
            return GROUPED.format(amount);
        }
    }

    /** Human form with the bank's currency symbol: {@code $1,234.56}. */
    public String withSymbol() {
        synchronized (GROUPED) {
            return (isNegative() ? "-$" : "$") + GROUPED.format(amount.abs());
        }
    }
}
