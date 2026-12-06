package com.delta.bank.store;

/** Thrown when the bank's data files cannot be read or written. */
public class DataStoreException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DataStoreException(String message, Throwable cause) {
        super(message, cause);
    }

    public DataStoreException(String message) {
        super(message);
    }
}
