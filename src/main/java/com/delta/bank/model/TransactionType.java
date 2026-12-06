package com.delta.bank.model;

/**
 * What a ledger entry represents.
 *
 * <p>{@link #signum()} says whether the entry adds to or removes from the balance, so the
 * ledger can be re-totalled independently of the stored balance — which is how you detect a
 * corrupted data file.</p>
 */
public enum TransactionType {

    OPENING("Opening deposit", +1),
    DEPOSIT("Deposit", +1),
    WITHDRAWAL("Withdrawal", -1),
    TRANSFER_IN("Transfer in", +1),
    TRANSFER_OUT("Transfer out", -1),
    INTEREST("Interest", +1),
    CLOSING("Closing payout", -1);

    private final String label;
    private final int signum;

    TransactionType(String label, int signum) {
        this.label = label;
        this.signum = signum;
    }

    public String label() {
        return label;
    }

    /** {@code +1} if the entry credits the account, {@code -1} if it debits it. */
    public int signum() {
        return signum;
    }

    public boolean isCredit() {
        return signum > 0;
    }

    @Override
    public String toString() {
        return label;
    }
}
