package com.sinarmart.pos.test;

import com.sinarmart.pos.model.Barang;
import com.sinarmart.pos.model.Transaksi;

public class DiskonTest {
    public void runAll() {
        TestRunner.test("Belanja di bawah Rp100.000 tidak mendapat diskon", () -> {
            Barang b = new Barang("B-01", "Gula Pasir", "Sembako", "Kg", 10000, 15000, 20, 2);
            Transaksi t = new Transaksi("TRX-001", "Kasir 1");
            t.tambahBarang(b, 4); // 4 * 15.000 = 60.000
            TestRunner.assertEquals(60000.0, t.getSubtotal(), 0.01, "Subtotal harus 60.000");
            TestRunner.assertEquals(0.0, t.getDiskon(), 0.01, "Diskon harus 0");
            TestRunner.assertEquals(60000.0, t.getTotalAkhir(), 0.01, "Total akhir harus 60.000");
        });

        TestRunner.test("Belanja tepat Rp100.000 TIDAK mendapat diskon", () -> {
            Barang b = new Barang("B-02", "Minyak", "Sembako", "L", 15000, 20000, 20, 2);
            Transaksi t = new Transaksi("TRX-002", "Kasir 1");
            t.tambahBarang(b, 5); // 5 * 20.000 = 100.000
            TestRunner.assertEquals(100000.0, t.getSubtotal(), 0.01, "Subtotal tepat 100.000");
            TestRunner.assertEquals(0.0, t.getDiskon(), 0.01, "Diskon tepat 100.000 harus 0 (aturan bisnis: > 100.000)");
            TestRunner.assertEquals(100000.0, t.getTotalAkhir(), 0.01, "Total akhir harus 100.000");
        });

        TestRunner.test("Belanja studi kasus Bukti 1 (Rp119.000) mendapat diskon 5% (Rp5.950)", () -> {
            Barang beras = new Barang("BRG-001", "Beras 5 kg", "Sembako", "Karung", 60000, 68000, 10, 2);
            Barang minyak = new Barang("BRG-002", "Minyak 1 L", "Sembako", "Pouch", 15000, 18000, 10, 2);
            Barang teh = new Barang("BRG-003", "Teh Botol", "Minuman", "Botol", 4000, 5000, 10, 2);

            Transaksi t = new Transaksi("TRX-20261205-0007", "Rina");
            t.tambahBarang(beras, 1);  // 68.000
            t.tambahBarang(minyak, 2); // 36.000
            t.tambahBarang(teh, 3);    // 15.000

            // Subtotal: 68.000 + 36.000 + 15.000 = 119.000
            // Diskon 5%: 119.000 * 0.05 = 5.950
            // Total Akhir: 119.000 - 5.950 = 113.050
            TestRunner.assertEquals(119000.0, t.getSubtotal(), 0.01, "Subtotal harus 119.000");
            TestRunner.assertEquals(5950.0, t.getDiskon(), 0.01, "Diskon 5% dari 119.000 harus 5.950");
            TestRunner.assertEquals(113050.0, t.getTotalAkhir(), 0.01, "Total akhir harus 113.050");
        });
    }
}
