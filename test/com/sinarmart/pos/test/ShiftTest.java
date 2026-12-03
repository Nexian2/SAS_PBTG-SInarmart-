package com.sinarmart.pos.test;

import com.sinarmart.pos.model.Barang;
import com.sinarmart.pos.model.PembayaranTunai;
import com.sinarmart.pos.model.Shift;
import com.sinarmart.pos.model.Transaksi;

public class ShiftTest {
    public void runAll() {
        TestRunner.test("Perhitungan selisih kas fisik laci kasir", () -> {
            Shift shift = new Shift("SHIFT-01", "Rina", 200000);

            Barang b = new Barang("B-01", "Barang A", "Kat", "Pcs", 50000, 119000, 10, 2);
            Transaksi t = new Transaksi("TRX-001", "Rina");
            t.tambahBarang(b, 1);
            t.selesaikanTransaksi(new PembayaranTunai(t.getTotalAkhir(), 120000));
            shift.catatTransaksi(t);

            TestRunner.assertEquals(313050.0, shift.getUangSeharusnyaDiLaci(), 0.01, "Uang di laci 313.050");

            shift.tutupShift(308050);
            TestRunner.assertEquals(-5000.0, shift.getSelisih(), 0.01, "Selisih -5.000");
            TestRunner.assertTrue(!shift.isAktif(), "Shift harus non-aktif");
        });

        TestRunner.test("Transaksi ditolak jika shift sudah ditutup", () -> {
            Shift shift = new Shift("SHIFT-02", "Rina", 100000);
            shift.tutupShift(100000);

            Barang b = new Barang("B-02", "Barang B", "Kat", "Pcs", 10000, 15000, 10, 2);
            Transaksi t = new Transaksi("TRX-002", "Rina");
            t.tambahBarang(b, 1);
            t.selesaikanTransaksi(new PembayaranTunai(t.getTotalAkhir(), 15000));

            boolean blocked = false;
            try {
                shift.catatTransaksi(t);
            } catch (IllegalStateException e) {
                blocked = true;
            }
            TestRunner.assertTrue(blocked, "Transaksi pada shift tertutup harus ditolak");
        });

        TestRunner.test("Shift kedua oleh kasir yang sama ditolak selama shift pertama aktif", () -> {
            java.util.List<Shift> daftarShift = new java.util.ArrayList<>();
            daftarShift.add(new Shift("SHIFT-03", "Rina", 100000));

            boolean blocked = false;
            try {
                Shift.validasiBukaShift(daftarShift, "Rina");
            } catch (IllegalStateException e) {
                blocked = true;
            }
            TestRunner.assertTrue(blocked, "Pembukaan shift kedua oleh kasir yang sama harus ditolak");
        });

        TestRunner.test("Shift kedua oleh kasir berbeda diizinkan, dan setelah ditutup kasir yang sama boleh buka lagi", () -> {
            java.util.List<Shift> daftarShift = new java.util.ArrayList<>();
            Shift pertama = new Shift("SHIFT-04", "Rina", 100000);
            daftarShift.add(pertama);

            // Kasir lain tidak terpengaruh
            Shift.validasiBukaShift(daftarShift, "Budi");

            // Setelah shift pertama ditutup, Rina boleh buka shift baru
            pertama.tutupShift(100000);
            Shift.validasiBukaShift(daftarShift, "Rina");
        });
    }
}
