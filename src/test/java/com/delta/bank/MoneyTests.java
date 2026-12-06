package com.delta.bank;

import com.delta.bank.model.Money;

import java.math.BigDecimal;

/** Money arithmetic — the class the original project did not have. */
public final class MoneyTests {

    private MoneyTests() {
    }

    public static void run() {
        Check.suite("Money");

        Check.equal("0.10 + 0.20 is exactly 0.30 (a double gives 0.30000000000000004)",
                "0.30", Money.parse("0.10").plus(Money.parse("0.20")).toString());

        Check.equal("amounts are held at two decimal places",
                "5.00", Money.of(5).toString());

        Check.equal("banker's rounding sends 2.345 to 2.34",
                "2.34", Money.of(new BigDecimal("2.345")).toString());

        Check.equal("banker's rounding sends 2.355 to 2.36",
                "2.36", Money.of(new BigDecimal("2.355")).toString());

        Check.equal("thousands separators and a currency symbol are accepted",
                "1234.56", Money.parse(" $1,234.56 ").toString());

        Check.equal("display form groups thousands",
                "1,234.56", Money.parse("1234.56").formatted());

        Check.equal("negative amounts print the sign before the symbol",
                "-$40.00", Money.of(-40).withSymbol());

        Check.that("subtraction can go negative, so callers must check before debiting",
                Money.of(10).minus(Money.of(25)).isNegative());

        Check.that("equality ignores trailing-zero differences in scale",
                Money.parse("5").equals(Money.parse("5.00")));

        Check.equal("3.5% a year on 1,000.00 is 2.92 a month",
                "2.92", Money.of(1000)
                        .times(new BigDecimal("0.035")
                                .divide(BigDecimal.valueOf(12), 10, java.math.RoundingMode.HALF_EVEN))
                        .toString());

        Check.throwsUp("empty text is not an amount",
                NumberFormatException.class, () -> Money.parse("   "));

        Check.throwsUp("letters are not an amount",
                NumberFormatException.class, () -> Money.parse("twenty"));
    }
}
