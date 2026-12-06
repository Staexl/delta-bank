package com.delta.bank.service;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Arrays;

/**
 * Password hashing with PBKDF2-HMAC-SHA256.
 *
 * <p>Three properties matter here and none of them were present in the original, which
 * compared against the literal string {@code "admin"}:</p>
 * <ul>
 *   <li>the stored value cannot be reversed into a password;</li>
 *   <li>a per-user random salt means two people with the same password get different
 *       stored values, so one cracked hash does not crack the other;</li>
 *   <li>the iteration count makes each guess deliberately expensive.</li>
 * </ul>
 *
 * <p>Verification uses a constant-time comparison so an attacker cannot learn how many
 * leading bytes they guessed correctly from how long the check took.</p>
 */
public final class PasswordHasher {

    /** OWASP's 2023 floor for PBKDF2-HMAC-SHA256. */
    public static final int DEFAULT_ITERATIONS = 600_000;

    private static final int SALT_BYTES = 16;
    private static final int KEY_BITS = 256;
    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";

    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordHasher() {
    }

    public static byte[] newSalt() {
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        return salt;
    }

    /**
     * Derives the stored digest.
     *
     * <p>Takes {@code char[]} rather than {@code String} on purpose: a String would sit in the
     * heap until garbage collection got round to it and could be captured in a memory dump.
     * The caller is expected to zero the array afterwards.</p>
     */
    public static byte[] hash(char[] password, byte[] salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, KEY_BITS);
        try {
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("This JVM cannot perform " + ALGORITHM, e);
        } finally {
            spec.clearPassword();
        }
    }

    /** Constant-time check of a candidate password against a stored digest. */
    public static boolean matches(char[] candidate, byte[] salt, int iterations, byte[] expected) {
        byte[] actual = hash(candidate, salt, iterations);
        try {
            return MessageDigest.isEqual(actual, expected);
        } finally {
            Arrays.fill(actual, (byte) 0);
        }
    }

    /** Overwrites a password buffer so it does not linger in memory. */
    public static void wipe(char[] password) {
        if (password != null) {
            Arrays.fill(password, '\0');
        }
    }
}
