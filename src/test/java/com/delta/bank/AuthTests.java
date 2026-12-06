package com.delta.bank;

import com.delta.bank.model.User;
import com.delta.bank.service.AuthService;
import com.delta.bank.service.BankException;
import com.delta.bank.service.PasswordHasher;
import com.delta.bank.store.InMemoryBankRepository;

import java.util.Arrays;

/** Sign-in, replacing the original's {@code username.equals("admin")}. */
public final class AuthTests {

    private AuthTests() {
    }

    private static char[] pw(String text) {
        return text.toCharArray();
    }

    public static void run() {
        hashing();
        signIn();
        lockout();
    }

    private static void hashing() {
        Check.suite("Password hashing");

        byte[] salt = PasswordHasher.newSalt();
        byte[] hash = PasswordHasher.hash(pw("correct-horse-7"), salt, 20_000);

        Check.equal("the digest is 256 bits", 32, hash.length);
        Check.that("the right password verifies",
                PasswordHasher.matches(pw("correct-horse-7"), salt, 20_000, hash));
        Check.that("a wrong password does not",
                !PasswordHasher.matches(pw("correct-horse-8"), salt, 20_000, hash));

        byte[] otherSalt = PasswordHasher.newSalt();
        byte[] otherHash = PasswordHasher.hash(pw("correct-horse-7"), otherSalt, 20_000);
        Check.that("the same password with a different salt gives a different digest, "
                        + "so one cracked hash does not crack the other",
                !Arrays.equals(hash, otherHash));

        char[] buffer = pw("secret-value-1");
        PasswordHasher.wipe(buffer);
        Check.that("wiping leaves nothing readable in the buffer",
                new String(buffer).equals("\0".repeat(14)));
    }

    private static void signIn() {
        Check.suite("Signing in");
        AuthService auth = new AuthService(new InMemoryBankRepository());

        Check.that("a fresh install has no operator and asks for setup",
                auth.needsFirstRunSetup());

        Check.throwsUp("the two passwords must match",
                BankException.class,
                () -> auth.createFirstAdministrator("admin", pw("correct-horse-7"),
                        pw("correct-horse-8")));

        Check.throwsUp("a weak password is refused",
                BankException.class,
                () -> auth.createFirstAdministrator("admin", pw("admin"), pw("admin")));

        User created = auth.createFirstAdministrator("admin", pw("correct-horse-7"),
                pw("correct-horse-7"));
        Check.equal("the administrator is created", "ADMIN", created.role());
        Check.that("setup is no longer offered", !auth.needsFirstRunSetup());

        Check.throwsUp("setup cannot be run a second time",
                BankException.class,
                () -> auth.createFirstAdministrator("admin2", pw("correct-horse-7"),
                        pw("correct-horse-7")));

        Check.equal("the right credential signs in",
                "admin", auth.signIn("admin", pw("correct-horse-7")).username());
        Check.equal("the username is not case-sensitive",
                "admin", auth.signIn("ADMIN", pw("correct-horse-7")).username());

        Check.throwsUp("the wrong password is refused",
                BankException.class, () -> auth.signIn("admin", pw("wrong-password-1")));
        Check.throwsUp("an unknown username is refused",
                BankException.class, () -> auth.signIn("nobody", pw("correct-horse-7")));
        Check.throwsUp("'admin'/'admin' — the original's hardcoded credential — does not work",
                BankException.class, () -> auth.signIn("admin", pw("admin")));
    }

    private static void lockout() {
        Check.suite("Lockout after repeated failures");
        AuthService auth = new AuthService(new InMemoryBankRepository());
        auth.createFirstAdministrator("teller", pw("correct-horse-7"), pw("correct-horse-7"));

        for (int attempt = 1; attempt <= 4; attempt++) {
            final int n = attempt;
            Check.throwsUp("failure " + n + " is refused but does not lock",
                    BankException.class, () -> auth.signIn("teller", pw("wrong-password-1")));
        }

        Check.throwsUp("the fifth failure locks the account",
                BankException.class, () -> auth.signIn("teller", pw("wrong-password-1")));

        Check.throwsUp("even the correct password is refused while locked",
                BankException.class, () -> auth.signIn("teller", pw("correct-horse-7")));
    }
}
