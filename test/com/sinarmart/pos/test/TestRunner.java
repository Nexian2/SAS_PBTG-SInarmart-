package com.sinarmart.pos.test;

import java.util.ArrayList;
import java.util.List;

/**
 * Test Runner mandiri untuk mengeksekusi rangkaian unit test otomatis (Automated Unit Tests)
 * tanpa membutuhkan konfigurasi Maven/Gradle eksternal.
 */
public class TestRunner {
    public interface TestCase {
        void run() throws Exception;
    }

    private static int passed = 0;
    private static int failed = 0;
    private static final List<String> errorMessages = new ArrayList<>();

    public static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("GAGAL: " + message);
        }
    }

    public static void assertEquals(double expected, double actual, double delta, String message) {
        if (Math.abs(expected - actual) > delta) {
            throw new AssertionError(String.format("GAGAL: %s [Ekspektasi: %.2f, Aktual: %.2f]", message, expected, actual));
        }
    }

    public static void assertEquals(Object expected, Object actual, String message) {
        if (expected == null && actual == null) return;
        if (expected != null && expected.equals(actual)) return;
        throw new AssertionError("GAGAL: " + message + " [Ekspektasi: " + expected + ", Aktual: " + actual + "]");
    }

    public static void test(String testName, TestCase testCase) {
        try {
            testCase.run();
            passed++;
            System.out.printf("  [LULUS] %s\n", testName);
        } catch (Throwable t) {
            failed++;
            String err = String.format("  [GAGAL] %s -> %s", testName, t.getMessage());
            errorMessages.add(err);
            System.err.println(err);
        }
    }

    public static void main(String[] args) {
        System.out.println("================================================================");
        System.out.println(" EKSEKUSI PENGUJIAN OTOMATIS (UNIT TEST) - TOKO SINAR MART");
        System.out.println("================================================================");

        System.out.println("\n1. Menguji Entitas Barang (BarangTest):");
        new BarangTest().runAll();

        System.out.println("\n2. Menguji Aturan Diskon 5% (DiskonTest):");
        new DiskonTest().runAll();

        System.out.println("\n3. Menguji Transaksi & Immutabilitas (TransaksiTest):");
        new TransaksiTest().runAll();

        System.out.println("\n4. Menguji Validasi Pembayaran (PembayaranTest):");
        new PembayaranTest().runAll();

        System.out.println("\n5. Menguji Shift & Selisih Kas (ShiftTest):");
        new ShiftTest().runAll();

        System.out.println("\n6. Menguji Sinkronisasi Idempotent Offline-to-Online (SinkronisasiIdempotentTest):");
        new SinkronisasiIdempotentTest().runAll();

        System.out.println("\n================================================================");
        System.out.printf("REKAP HASIL UJI: Total: %d | Lulus: %d | Gagal: %d\n", (passed + failed), passed, failed);
        System.out.println("================================================================");

        if (failed > 0) {
            System.exit(1);
        }
    }
}
