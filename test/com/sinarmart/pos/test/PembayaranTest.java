package com.sinarmart.pos.test;

import com.sinarmart.pos.model.PembayaranNonTunai;
import com.sinarmart.pos.model.PembayaranTunai;

public class PembayaranTest {
    public void runAll() {
        TestRunner.test("Pembayaran tunai nominal pas memiliki kembalian Rp0", () -> {
            PembayaranTunai bayar = new PembayaranTunai(50000, 50000);
            TestRunner.assertTrue(bayar.validasi(), "Pembayaran pas harus valid");
            TestRunner.assertEquals(0.0, bayar.hitungKembalian(), 0.01, "Kembalian harus 0");
        });

        TestRunner.test("Pembayaran tunai nominal kurang wajib ditolak", () -> {
            PembayaranTunai bayar = new PembayaranTunai(50000, 45000);
            TestRunner.assertTrue(!bayar.validasi(), "Pembayaran kurang harus tidak valid");
            boolean thrown = false;
            try {
                bayar.hitungKembalian();
            } catch (IllegalStateException e) {
                thrown = true;
            }
            TestRunner.assertTrue(thrown, "Mengambil kembalian saat nominal kurang harus melempar exception");
        });

        TestRunner.test("Kalkulasi kembalian tunai sesuai Bukti 1 (Total Rp113.050, Tunai Rp120.000)", () -> {
            PembayaranTunai bayar = new PembayaranTunai(113050, 120000);
            TestRunner.assertTrue(bayar.validasi(), "Pembayaran harus valid");
            // 120.000 - 113.050 = 6.950
            TestRunner.assertEquals(6950.0, bayar.hitungKembalian(), 0.01, "Kembalian harus Rp6.950");
        });

        TestRunner.test("Pembayaran non-tunai (QRIS) selalu memiliki kembalian Rp0", () -> {
            PembayaranNonTunai qris = new PembayaranNonTunai("QRIS", 75000, "QRIS-REF-9988");
            TestRunner.assertTrue(qris.validasi(), "QRIS dengan referensi sah harus valid");
            TestRunner.assertEquals(0.0, qris.hitungKembalian(), 0.01, "Kembalian QRIS harus 0");
        });
    }
}
