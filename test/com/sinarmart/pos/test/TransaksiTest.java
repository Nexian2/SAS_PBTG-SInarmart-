package com.sinarmart.pos.test;

import com.sinarmart.pos.model.Barang;
import com.sinarmart.pos.model.PembayaranTunai;
import com.sinarmart.pos.model.Transaksi;

public class TransaksiTest {
    public void runAll() {
        TestRunner.test("Setiap transaksi memiliki Idempotency Key unik", () -> {
            Transaksi t1 = new Transaksi("TRX-01", "Kasir 1");
            Transaksi t2 = new Transaksi("TRX-02", "Kasir 1");
            TestRunner.assertTrue(t1.getIdempotencyKey() != null && !t1.getIdempotencyKey().isEmpty(), "Key t1 tidak boleh kosong");
            TestRunner.assertTrue(!t1.getIdempotencyKey().equals(t2.getIdempotencyKey()), "Key t1 dan t2 harus unik");
        });

        TestRunner.test("Stok barang fisik berkurang setelah transaksi lunas", () -> {
            Barang b = new Barang("BRG-01", "Beras", "Sembako", "Kg", 50000, 60000, 10, 2);
            Transaksi t = new Transaksi("TRX-03", "Rina");
            t.tambahBarang(b, 3);
            TestRunner.assertEquals(10, b.getStok(), 0, "Stok awal sebelum lunas masih 10");

            t.selesaikanTransaksi(new PembayaranTunai(t.getTotalAkhir(), 200000));
            TestRunner.assertTrue(t.isLunas(), "Transaksi harus berstatus lunas");
            TestRunner.assertEquals(7, b.getStok(), 0, "Stok harus berkurang menjadi 7 setelah pelunasan");
        });

        TestRunner.test("Transaksi yang sudah lunas tidak dapat diubah (Immutable)", () -> {
            Barang b = new Barang("BRG-02", "Minyak", "Sembako", "L", 15000, 18000, 10, 2);
            Transaksi t = new Transaksi("TRX-04", "Rina");
            t.tambahBarang(b, 2);
            t.selesaikanTransaksi(new PembayaranTunai(t.getTotalAkhir(), 50000));

            boolean modifyBlocked = false;
            try {
                t.tambahBarang(b, 1);
            } catch (IllegalStateException e) {
                modifyBlocked = true;
            }
            TestRunner.assertTrue(modifyBlocked, "Menambah barang pada transaksi lunas harus ditolak");

            boolean deleteBlocked = false;
            try {
                t.hapusBarang(b.getKodeBarang());
            } catch (IllegalStateException e) {
                deleteBlocked = true;
            }
            TestRunner.assertTrue(deleteBlocked, "Menghapus barang pada transaksi lunas harus ditolak");
        });
    }
}
