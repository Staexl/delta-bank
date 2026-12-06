package com.delta.bank.model;

/** Lifecycle state of an account. Only {@link #ACTIVE} accounts may transact. */
public enum AccountStatus {

    ACTIVE("Active"),
    FROZEN("Frozen"),
    CLOSED("Closed");

    private final String label;

    AccountStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
