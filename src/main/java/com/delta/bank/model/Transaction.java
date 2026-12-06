package com.delta.bank.model;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * One immutable line in the ledger.
 *
 * <p>The original project's "Transaction History" screen was a {@code JTable} holding four
 * hard-coded rows of {@code null}. Here every balance change writes an entry, and the entry
 * records the balance <em>after</em> it — so a statement can be printed without replaying
 * the whole history, and a corrupted balance is detectable by replaying it anyway.</p>
 *
 * @param counterparty the other account in a transfer, or {@code null} for anything else
 */
public record Transaction(long id,
                          LocalDateTime at,
                          long accountNumber,
                          TransactionType type,
                          Money amount,
                          Money balanceAfter,
                          Long counterparty,
                          String description) {

    public Transaction {
        Objects.requireNonNull(at, "at");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(balanceAfter, "balanceAfter");
        description = description == null ? "" : description;
        if (amount.isNegative()) {
            throw new IllegalArgumentException("transaction amount is stored unsigned; use the type's signum");
        }
    }

    /** The amount with its ledger sign applied: negative for withdrawals and transfers out. */
    public Money signedAmount() {
        return type.isCredit() ? amount : amount.negated();
    }
}
