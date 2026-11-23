package com.sinarmart.pos.test;

import java.util.ArrayList;
import java.util.List;

public class TestRunner {
    public interface TestCase {
        void run() throws Exception;
    }

    private static int passed = 0;
    private static int failed = 0;
    private static final List<String> errorMessages = new ArrayList<>();

    public static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("FAIL: " + message);
        }
    }

    public static void assertEquals(double expected, double actual, double delta, String message) {
        if (Math.abs(expected - actual) > delta) {
            throw new AssertionError(String.format("FAIL: %s (expected: %.2f, actual: %.2f)", message, expected, actual));
        }
    }

    public static void assertEquals(Object expected, Object actual, String message) {
        if (expected == null && actual == null) return;
        if (expected != null && expected.equals(actual)) return;
        throw new AssertionError("FAIL: " + message + " (expected: " + expected + ", actual: " + actual + ")");
    }

    public static void test(String testName, TestCase testCase) {
        try {
            testCase.run();
            passed++;
            System.out.println("  [PASS] " + testName);
        } catch (Throwable t) {
            failed++;
            String err = "  [FAIL] " + testName + " -> " + t.getMessage();
            errorMessages.add(err);
            System.err.println(err);
        }
    }

    public static void main(String[] args) {
        System.out.println("=== RUNNING UNIT TESTS ===");

        System.out.println("\n[1] BarangTest:");
        new BarangTest().runAll();

        System.out.println("\n[2] DiskonTest:");
        new DiskonTest().runAll();

        System.out.println("\n[3] TransaksiTest:");
        new TransaksiTest().runAll();

        System.out.println("\n[4] PembayaranTest:");
        new PembayaranTest().runAll();

        System.out.println("\n[5] ShiftTest:");
        new ShiftTest().runAll();

        System.out.println("\n[6] SinkronisasiIdempotentTest:");
        new SinkronisasiIdempotentTest().runAll();

        System.out.println("\n=== SUMMARY: " + passed + " passed, " + failed + " failed ===");

        if (failed > 0) {
            System.exit(1);
        }
    }
}
