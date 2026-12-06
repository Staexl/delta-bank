package com.delta.bank;

/** Runs every suite. Exits non-zero if anything failed, so a script can gate on it. */
public final class TestMain {

    private TestMain() {
    }

    public static void main(String[] args) {
        System.out.println();
        System.out.println("  Delta Bank — test suite");
        System.out.println("  ============================================================");

        MoneyTests.run();
        ValidatorTests.run();
        BankServiceTests.run();
        StoreTests.run();
        AuthTests.run();
        DemoDataTests.run();

        System.exit(Check.summarise());
    }
}
