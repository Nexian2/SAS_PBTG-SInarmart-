package com.sinarmart.pos.test;

import com.sinarmart.pos.model.PembayaranNonTunai;
import com.sinarmart.pos.model.PembayaranTunai;

public class PembayaranTest {
    public void runAll() {
        TestRunner.test("Pembayaran tunai nominal pas kembalian 0", () -> {
            PembayaranTunai bayar = new PembayaranTunai(50000, 50000);
            TestRunner.assertTrue(bayar.validasi(), "Harus valid");
            TestRunner.assertEquals(0.0, bayar.hitungKembalian(), 0.01, "Kembalian 0");
        });

        TestRunner.test("Pembayaran tunai nominal kurang harus ditolak", () -> {
            PembayaranTunai bayar = new PembayaranTunai(50000, 45000);
            TestRunner.assertTrue(!bayar.validasi(), "Harus false");
            boolean thrown = false;
            try {
                bayar.hitungKembalian();
            } catch (IllegalStateException e) {
                thrown = true;
            }
            TestRunner.assertTrue(thrown, "Exception jika uang kurang");
        });

        TestRunner.test("Kalkulasi kembalian tunai (Total 113.050, Tunai 120.000)", () -> {
            PembayaranTunai bayar = new PembayaranTunai(113050, 120000);
            TestRunner.assertTrue(bayar.validasi(), "Harus valid");
            TestRunner.assertEquals(6950.0, bayar.hitungKembalian(), 0.01, "Kembalian 6.950");
        });

        TestRunner.test("Pembayaran non-tunai kembalian selalu 0", () -> {
            PembayaranNonTunai qris = new PembayaranNonTunai("QRIS", 75000, "REF-123");
            TestRunner.assertTrue(qris.validasi(), "Harus valid");
            TestRunner.assertEquals(0.0, qris.hitungKembalian(), 0.01, "Kembalian 0");
        });
    }
}
