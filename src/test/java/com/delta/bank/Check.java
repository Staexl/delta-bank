package com.delta.bank;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * A tiny assertion harness.
 *
 * <p>Hand-rolled so the suite runs with nothing but a JDK — no JUnit jar to download, no
 * build tool to install. Each check prints a line; a failure records the reason and the
 * runner exits non-zero.</p>
 */
public final class Check {

    private static final List<String> failures = new ArrayList<>();
    private static int passed;
    private static String suite = "";

    private Check() {
    }

    public static void suite(String name) {
        suite = name;
        System.out.println();
        System.out.println("  " + name);
    }

    public static void that(String description, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("    PASS  " + description);
        } else {
            failures.add(suite + " > " + description);
            System.out.println("    FAIL  " + description);
        }
    }

    public static void equal(String description, Object expected, Object actual) {
        boolean ok = expected == null ? actual == null : expected.equals(actual);
        if (ok) {
            passed++;
            System.out.println("    PASS  " + description);
        } else {
            failures.add(suite + " > " + description
                    + "  (expected <" + expected + ">, got <" + actual + ">)");
            System.out.println("    FAIL  " + description
                    + "  expected <" + expected + ">, got <" + actual + ">");
        }
    }

    /** Asserts that running {@code action} throws {@code expected}. */
    public static void throwsUp(String description, Class<? extends Throwable> expected, Runnable action) {
        try {
            action.run();
            failures.add(suite + " > " + description + "  (nothing was thrown)");
            System.out.println("    FAIL  " + description + "  nothing was thrown");
        } catch (Throwable thrown) {
            if (expected.isInstance(thrown)) {
                passed++;
                System.out.println("    PASS  " + description
                        + "  (" + thrown.getMessage() + ")");
            } else {
                failures.add(suite + " > " + description
                        + "  (expected " + expected.getSimpleName()
                        + ", got " + thrown.getClass().getSimpleName() + ")");
                System.out.println("    FAIL  " + description + "  wrong type: " + thrown);
            }
        }
    }

    /** Runs a block and fails the check if it throws. */
    public static <T> T doesNotThrow(String description, Supplier<T> action) {
        try {
            T value = action.get();
            passed++;
            System.out.println("    PASS  " + description);
            return value;
        } catch (Throwable thrown) {
            failures.add(suite + " > " + description + "  (threw " + thrown + ")");
            System.out.println("    FAIL  " + description + "  threw " + thrown);
            return null;
        }
    }

    public static int summarise() {
        System.out.println();
        System.out.println("  ------------------------------------------------------------");
        if (failures.isEmpty()) {
            System.out.println("  " + passed + " checks passed.");
            return 0;
        }
        System.out.println("  " + passed + " passed, " + failures.size() + " FAILED:");
        for (String failure : failures) {
            System.out.println("    - " + failure);
        }
        return 1;
    }
}
