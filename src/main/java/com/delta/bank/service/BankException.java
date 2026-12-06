package com.delta.bank.service;

/**
 * A rule the caller broke. Always carries a message written for the person at the terminal,
 * not for a log file — the UI shows {@link #getMessage()} verbatim.
 */
public class BankException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String field;

    public BankException(String message) {
        this(message, null);
    }

    public BankException(String message, String field) {
        super(message);
        this.field = field;
    }

    /** The form field at fault, if the error came from one. May be {@code null}. */
    public String field() {
        return field;
    }
}
