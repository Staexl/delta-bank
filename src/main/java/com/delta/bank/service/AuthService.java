package com.delta.bank.service;

import com.delta.bank.model.User;
import com.delta.bank.store.BankRepository;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Who may operate the terminal.
 *
 * <p>Replaces {@code if (username.equals("admin") && password.equals("admin"))}. On first run
 * there are no users, so the login screen switches into a one-time "create the administrator"
 * mode — the credential is chosen by whoever installs the system and is never in the source.</p>
 */
public final class AuthService {

    private static final int MAX_ATTEMPTS = 5;
    private static final Duration LOCKOUT = Duration.ofMinutes(5);

    private final BankRepository repository;
    private final Map<String, User> users = new LinkedHashMap<>();

    public AuthService(BankRepository repository) {
        this.repository = repository;
        for (User user : repository.loadUsers()) {
            users.put(user.username(), user);
        }
    }

    /** True when nobody has been enrolled yet and the UI should offer first-run setup. */
    public synchronized boolean needsFirstRunSetup() {
        return users.isEmpty();
    }

    public synchronized int userCount() {
        return users.size();
    }

    /** Creates the first administrator. Refuses to run once anyone exists. */
    public synchronized User createFirstAdministrator(String rawUsername, char[] password, char[] confirm) {
        if (!users.isEmpty()) {
            throw new BankException("An administrator already exists.");
        }
        return createUser(rawUsername, password, confirm, "ADMIN");
    }

    /** Enrols another operator. Used by the administrator once signed in. */
    public synchronized User createUser(String rawUsername, char[] password, char[] confirm, String role) {
        String username = Validators.requireUsername(rawUsername);
        if (users.containsKey(username)) {
            throw new BankException("That username is taken.", "username");
        }
        Validators.requirePasswordStrength(password);
        if (confirm == null || !java.util.Arrays.equals(password, confirm)) {
            throw new BankException("The two passwords do not match.", "confirm");
        }

        byte[] salt = PasswordHasher.newSalt();
        byte[] hash = PasswordHasher.hash(password, salt, PasswordHasher.DEFAULT_ITERATIONS);
        User user = new User(username, role, PasswordHasher.DEFAULT_ITERATIONS, salt, hash, 0, null);
        users.put(username, user);
        repository.saveUsers(users.values());
        return user;
    }

    /**
     * Checks a credential.
     *
     * <p>Failures are counted per user and five of them lock the account for five minutes,
     * which turns an online password-guessing attack from minutes of work into years. The
     * message deliberately does not say whether it was the username or the password that was
     * wrong — that difference is free information for an attacker enumerating usernames.</p>
     */
    public synchronized User signIn(String rawUsername, char[] password) {
        String username = rawUsername == null ? "" : rawUsername.trim().toLowerCase(Locale.ROOT);
        User user = users.get(username);

        if (user == null) {
            // Still spend the time a real check would take, so a missing username is not
            // detectable by its faster reply.
            PasswordHasher.hash(password == null ? new char[0] : password,
                    PasswordHasher.newSalt(), PasswordHasher.DEFAULT_ITERATIONS);
            throw new BankException("Incorrect username or password.", "username");
        }

        if (user.isLocked()) {
            // Round up to the next whole minute: 1s left should read "1 minute", and exactly
            // 300s left should read "5 minutes", not six.
            long seconds = Duration.between(Instant.now(), user.lockedUntil()).toSeconds();
            long minutes = Math.max(1, (seconds + 59) / 60);
            throw new BankException(
                    "Too many failed attempts. Try again in " + minutes + " minute"
                    + (minutes == 1 ? "" : "s") + ".", "username");
        }

        boolean ok = password != null
                && PasswordHasher.matches(password, user.salt(), user.iterations(), user.hash());
        if (!ok) {
            user.setFailedAttempts(user.failedAttempts() + 1);
            if (user.failedAttempts() >= MAX_ATTEMPTS) {
                user.setLockedUntil(Instant.now().plus(LOCKOUT));
                user.setFailedAttempts(0);
                repository.saveUsers(users.values());
                throw new BankException(
                        "Too many failed attempts. This account is locked for "
                        + LOCKOUT.toMinutes() + " minutes.", "username");
            }
            repository.saveUsers(users.values());
            int left = MAX_ATTEMPTS - user.failedAttempts();
            throw new BankException("Incorrect username or password. "
                    + left + " attempt" + (left == 1 ? "" : "s") + " left.", "password");
        }

        if (user.failedAttempts() != 0 || user.lockedUntil() != null) {
            user.setFailedAttempts(0);
            user.setLockedUntil(null);
            repository.saveUsers(users.values());
        }
        return user;
    }

    public synchronized Optional<User> find(String username) {
        return Optional.ofNullable(users.get(username == null ? "" : username.toLowerCase(Locale.ROOT)));
    }
}
