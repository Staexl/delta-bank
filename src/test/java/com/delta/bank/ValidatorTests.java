package com.delta.bank;

import com.delta.bank.service.BankException;
import com.delta.bank.service.Validators;

/**
 * Input rules, with explicit coverage of the three the original got wrong.
 */
public final class ValidatorTests {

    private ValidatorTests() {
    }

    public static void run() {
        Check.suite("Validators — regressions from the original project");

        Check.equal("a name with spaces is accepted (the original's ^[a-zA-Z]+$ rejected it)",
                "Omar El Atty", Validators.requireName("  Omar   El Atty  "));

        Check.equal("hyphens and apostrophes are accepted",
                "Anne-Marie O'Brien", Validators.requireName("Anne-Marie O'Brien"));

        Check.equal("non-Latin letters are accepted",
                "عمر", Validators.requireName("عمر"));

        Check.equal("a university address is accepted (the original allowed only "
                        + "gmail/yahoo/outlook)",
                "s.hassan@aucegypt.edu", Validators.requireEmail(" S.Hassan@AUCEgypt.edu "));

        Check.equal("an international number is accepted (the original demanded exactly 11 digits)",
                "+201001234567", Validators.requirePhone("+20 100 123 4567"));

        Check.equal("a local 11-digit number still works",
                "01001234567", Validators.requirePhone("010-0123-4567"));

        Check.suite("Validators — rejections");

        Check.throwsUp("a name of digits is rejected",
                BankException.class, () -> Validators.requireName("12345"));

        Check.throwsUp("an empty name is rejected",
                BankException.class, () -> Validators.requireName("   "));

        Check.throwsUp("text with no @ is not an email",
                BankException.class, () -> Validators.requireEmail("nobody.example.com"));

        Check.throwsUp("a six-digit phone number is too short",
                BankException.class, () -> Validators.requirePhone("123456"));

        Check.throwsUp("zero is not a transaction amount",
                BankException.class, () -> Validators.requireAmount("0", "amount"));

        Check.throwsUp("a negative transaction amount is rejected",
                BankException.class, () -> Validators.requireAmount("-50", "amount"));

        Check.throwsUp("an amount over the single-transaction ceiling is rejected",
                BankException.class, () -> Validators.requireAmount("1000000.01", "amount"));

        Check.throwsUp("a short password is rejected",
                BankException.class, () -> Validators.requirePasswordStrength("abc123".toCharArray()));

        Check.throwsUp("a password of only letters is rejected",
                BankException.class,
                () -> Validators.requirePasswordStrength("abcdefghijkl".toCharArray()));

        Check.doesNotThrow("a ten-character mixed password is accepted", () -> {
            Validators.requirePasswordStrength("correct-horse-7".toCharArray());
            return true;
        });

        Check.equal("an account number keeps only its digits",
                1000000001L, Validators.requireAccountNumber("1000 000 001", "account"));
    }
}
