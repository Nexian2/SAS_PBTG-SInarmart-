package com.sinarmart.pos.test;

import com.sinarmart.pos.model.Barang;
import com.sinarmart.pos.model.PembayaranTunai;
import com.sinarmart.pos.model.Shift;
import com.sinarmart.pos.model.Transaksi;

public class ShiftTest {
    public void runAll() {
        TestRunner.test("Perhitungan selisih kas fisik laci kasir benar", () -> {
            // Modal awal Rp200.000 (sesuai Bukti 5)
            Shift shift = new Shift("SHIFT-01", "Rina", 200000);

            // Transaksi tunai Rp113.050 (sesuai Bukti 1)
            Barang b = new Barang("B-01", "Barang A", "Kat", "Pcs", 50000, 119000, 10, 2);
            Transaksi t = new Transaksi("TRX-001", "Rina");
            t.tambahBarang(b, 1); // Subtotal 119.000, diskon 5.950, total 113.050
            t.selesaikanTransaksi(new PembayaranTunai(t.getTotalAkhir(), 120000));
            shift.catatTransaksi(t);

            // Uang seharusnya di laci = 200.000 + 113.050 = 313.050
            TestRunner.assertEquals(313050.0, shift.getUangSeharusnyaDiLaci(), 0.01, "Uang seharusnya di laci harus 313.050");

            // Skenario Bukti 5: Uang fisik di laci Rp308.050 (karena ada ambil Rp5.000 tanpa catatan)
            // Selisih = 308.050 - 313.050 = -5.000 (kurang Rp5.000)
            shift.tutupShift(308050);
            TestRunner.assertEquals(-5000.0, shift.getSelisih(), 0.01, "Selisih kas harus -Rp5.000 (defisit Rp5.000)");
            TestRunner.assertTrue(!shift.isAktif(), "Shift harus terkunci/tidak aktif setelah ditutup");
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
            TestRunner.assertTrue(blocked, "Mencatat transaksi ke shift tertutup harus ditolak");
        });
    }
}
