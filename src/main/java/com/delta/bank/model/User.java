package com.delta.bank.model;

import java.time.Instant;
import java.util.Objects;

/**
 * A teller or administrator who can sign in to the terminal.
 *
 * <p>The original project compared the typed username and password to the literals
 * {@code "admin"} and {@code "admin"} in the source. Here only a salted PBKDF2 digest is
 * stored — the password itself is never written to disk and never held in a {@code String}.</p>
 */
public final class User {

    private final String username;
    private final String role;
    private final int iterations;
    private final byte[] salt;
    private final byte[] hash;

    private int failedAttempts;
    private Instant lockedUntil;

    public User(String username,
                String role,
                int iterations,
                byte[] salt,
                byte[] hash,
                int failedAttempts,
                Instant lockedUntil) {
        this.username = Objects.requireNonNull(username, "username");
        this.role = Objects.requireNonNull(role, "role");
        this.iterations = iterations;
        this.salt = salt.clone();
        this.hash = hash.clone();
        this.failedAttempts = failedAttempts;
        this.lockedUntil = lockedUntil;
    }

    public String username() {
        return username;
    }

    public String role() {
        return role;
    }

    public int iterations() {
        return iterations;
    }

    public byte[] salt() {
        return salt.clone();
    }

    public byte[] hash() {
        return hash.clone();
    }

    public int failedAttempts() {
        return failedAttempts;
    }

    public void setFailedAttempts(int failedAttempts) {
        this.failedAttempts = failedAttempts;
    }

    public Instant lockedUntil() {
        return lockedUntil;
    }

    public void setLockedUntil(Instant lockedUntil) {
        this.lockedUntil = lockedUntil;
    }

    public boolean isLocked() {
        return lockedUntil != null && lockedUntil.isAfter(Instant.now());
    }
}
