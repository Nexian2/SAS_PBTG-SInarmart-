package com.sinarmart.pos.test;

import com.sinarmart.pos.model.Barang;

public class BarangTest {
    public void runAll() {
        TestRunner.test("Harga jual tidak boleh lebih rendah dari harga beli", () -> {
            boolean thrown = false;
            try {
                new Barang("B-TEST", "Barang Murah", "Kategori", "Pcs", 10000, 8000, 10, 2);
            } catch (IllegalArgumentException e) {
                thrown = true;
            }
            TestRunner.assertTrue(thrown, "Exception harus muncul jika harga jual < beli");
        });

        TestRunner.test("Pengurangan stok berhasil jika stok cukup", () -> {
            Barang b = new Barang("B-01", "Beras", "Sembako", "Kg", 10000, 12000, 10, 2);
            boolean ok = b.kurangiStok(4);
            TestRunner.assertTrue(ok, "Pengurangan stok harus berhasil");
            TestRunner.assertEquals(6, b.getStok(), 0, "Sisa stok harus 6");
        });

        TestRunner.test("Pengurangan stok gagal jika stok tidak cukup", () -> {
            Barang b = new Barang("B-02", "Minyak", "Sembako", "L", 15000, 18000, 3, 1);
            boolean ok = b.kurangiStok(5);
            TestRunner.assertTrue(!ok, "Pengurangan stok harus gagal");
            TestRunner.assertEquals(3, b.getStok(), 0, "Stok tidak boleh berkurang");
        });

        TestRunner.test("Peringatan stok minimum", () -> {
            Barang b = new Barang("B-03", "Sabun", "Toiletries", "Pcs", 3000, 4500, 3, 3);
            TestRunner.assertTrue(b.isStokMenipis(), "isStokMenipis harus true");
            b.tambahStok(2);
            TestRunner.assertTrue(!b.isStokMenipis(), "isStokMenipis harus false");
        });
    }
}
