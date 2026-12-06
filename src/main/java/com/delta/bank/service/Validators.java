package com.delta.bank.service;

import com.delta.bank.model.Money;

import java.util.regex.Pattern;

/**
 * Input rules, in one place.
 *
 * <p>The original project validated inline inside a button handler, and got it wrong three
 * ways: names had to match {@code ^[a-zA-Z]+$} (so "Omar El Atty" was rejected), email had
 * to end in gmail/yahoo/outlook (so no company or university address could open an account),
 * and phone had to be exactly eleven digits (so no country code and no other country). Worse,
 * the "same name/email/phone" branch showed an error and then fell through to succeed anyway
 * because it was missing a {@code return}.</p>
 */
public final class Validators {

    /**
     * Letters from any alphabet, plus the punctuation that legitimately appears in names —
     * including the comma, for "Martin Luther King, Jr." and for registers kept surname-first.
     */
    private static final Pattern NAME = Pattern.compile("^[\\p{L}][\\p{L} .,'\\-]{1,59}$");

    /** Practical email shape: something@something.tld. Deliberately permissive. */
    private static final Pattern EMAIL =
            Pattern.compile("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$");

    /** Digits left after stripping the formatting people type into phone fields. */
    private static final Pattern PHONE_NOISE = Pattern.compile("[\\s()\\-.]");

    /** The largest amount a single transaction may move. */
    public static final Money MAX_TRANSACTION = Money.of(1_000_000);

    private Validators() {
    }

    public static String requireName(String raw) {
        String name = raw == null ? "" : raw.trim().replaceAll("\\s+", " ");
        if (name.isEmpty()) {
            throw new BankException("Enter the account holder's name.", "name");
        }
        if (!NAME.matcher(name).matches()) {
            throw new BankException(
                    "Use 2-60 characters: letters, spaces, hyphens, commas and apostrophes only.",
                    "name");
        }
        return name;
    }

    public static String requireEmail(String raw) {
        String email = raw == null ? "" : raw.trim().toLowerCase();
        if (email.isEmpty()) {
            throw new BankException("Enter an email address.", "email");
        }
        if (email.length() > 120 || !EMAIL.matcher(email).matches()) {
            throw new BankException("That does not look like an email address.", "email");
        }
        return email;
    }

    /**
     * Normalises a phone number to digits, keeping a leading {@code +}.
     * Accepts 7-15 digits, which is the range the international numbering plan allows.
     */
    public static String requirePhone(String raw) {
        String trimmed = raw == null ? "" : raw.trim();
        if (trimmed.isEmpty()) {
            throw new BankException("Enter a phone number.", "phone");
        }
        boolean international = trimmed.startsWith("+");
        String digits = PHONE_NOISE.matcher(international ? trimmed.substring(1) : trimmed)
                                   .replaceAll("");
        if (!digits.matches("\\d{7,15}")) {
            throw new BankException(
                    "Enter 7-15 digits, optionally starting with a country code (+20, +1 ...).",
                    "phone");
        }
        return international ? "+" + digits : digits;
    }

    /** Parses an amount typed by a user and checks it is a sane sum of money. */
    public static Money requireAmount(String raw, String field) {
        Money amount;
        try {
            amount = Money.parse(raw);
        } catch (NumberFormatException e) {
            throw new BankException("Enter the amount as a number, for example 250.00", field);
        }
        if (!amount.isPositive()) {
            throw new BankException("The amount must be greater than zero.", field);
        }
        if (amount.greaterThan(MAX_TRANSACTION)) {
            throw new BankException(
                    "A single transaction cannot exceed " + MAX_TRANSACTION.withSymbol() + ".", field);
        }
        return amount;
    }

    /** Parses an account number typed by a user, ignoring the spaces the UI displays. */
    public static long requireAccountNumber(String raw, String field) {
        String digits = raw == null ? "" : raw.replaceAll("[\\s\\-]", "");
        if (digits.isEmpty()) {
            throw new BankException("Enter an account number.", field);
        }
        if (!digits.matches("\\d{1,19}")) {
            throw new BankException("An account number is digits only.", field);
        }
        return Long.parseLong(digits);
    }

    /**
     * Password policy for staff logins. Modest on purpose: length carries far more strength
     * than a zoo of required character classes, and rules people cannot follow get written
     * on sticky notes.
     */
    public static void requirePasswordStrength(char[] password) {
        if (password == null || password.length < 10) {
            throw new BankException("Use at least 10 characters.", "password");
        }
        if (password.length > 200) {
            throw new BankException("That password is too long.", "password");
        }
        boolean hasLetter = false;
        boolean hasOther = false;
        for (char c : password) {
            if (Character.isLetter(c)) {
                hasLetter = true;
            } else {
                hasOther = true;
            }
        }
        if (!hasLetter || !hasOther) {
            throw new BankException("Mix letters with at least one digit or symbol.", "password");
        }
    }

    public static String requireUsername(String raw) {
        String username = raw == null ? "" : raw.trim().toLowerCase();
        if (!username.matches("^[a-z0-9._\\-]{3,32}$")) {
            throw new BankException(
                    "Usernames are 3-32 characters: letters, digits, dot, dash or underscore.",
                    "username");
        }
        return username;
    }
}
