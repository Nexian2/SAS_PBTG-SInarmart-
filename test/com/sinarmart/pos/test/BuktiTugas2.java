package com.sinarmart.pos.test;

import com.sinarmart.pos.model.Barang;
import com.sinarmart.pos.model.PembayaranTunai;
import com.sinarmart.pos.model.Transaksi;
import com.sinarmart.pos.service.Struk;

/**
 * Demo pembuktian Tugas 2a:
 * perhitungan subtotal, diskon 5%, total, dan kembalian untuk empat kasus.
 *
 * Jalankan untuk menghasilkan bukti (screenshot terminal):
 * java -cp bin:lib/mysql-connector-j-26.7.0.jar com.sinarmart.pos.test.BuktiTugas2
 */
public class BuktiTugas2 {

    public static void main(String[] args) {
        Barang beras = new Barang("BRG-001", "Beras 5 kg", "Sembako", "Karung", 60000, 68000, 100, 5);
        Barang minyak = new Barang("BRG-002", "Minyak 1 L", "Sembako", "Pouch", 15000, 18000, 120, 10);
        Barang teh = new Barang("BRG-003", "Teh Botol", "Minuman", "Botol", 4000, 5000, 200, 10);
        Barang air = new Barang("BRG-004", "Air Mineral 600ml", "Minuman", "Botol", 2500, 3500, 200, 12);
        Barang gula = new Barang("BRG-005", "Gula Pasir 1 kg", "Sembako", "Bungkus", 14000, 17500, 100, 5);
        Barang sabun = new Barang("BRG-006", "Sabun Mandi", "Perlengkapan Mandi", "Batang", 3000, 4500, 150, 8);

        System.out.println("==============================================================");
        System.out.println(" BUKTI TUGAS 2a: SUBTOTAL, DISKON 5%, TOTAL, DAN KEMBALIAN");
        System.out.println("==============================================================");

        kasus("Transaksi Bukti 1 (Beras, Minyak, Teh Botol)",
                new Barang[]{beras, minyak, teh},
                new int[]{1, 2, 3},
                120000);

        kasus("Belanja tepat Rp100.000 (tanpa diskon)",
                new Barang[]{beras, minyak, air},
                new int[]{1, 1, 4},
                100000);

        kasus("Belanja Rp99.000 (tanpa diskon)",
                new Barang[]{teh, air, gula, sabun},
                new int[]{1, 3, 4, 3},
                100000);

        kasus("Belanja Rp150.000 (diskon 5%)",
                new Barang[]{beras, air},
                new int[]{2, 4},
                150000);

        System.out.println();
        System.out.println("KESIMPULAN: diskon 5% hanya diberikan bila subtotal > Rp100.000.");
        System.out.println("==============================================================");
    }

    private static void kasus(String nama, Barang[] barang, int[] qty, double tunai) {
        Transaksi t = new Transaksi("TRX-UJI-" + System.nanoTime(), "Rina");
        for (int i = 0; i < barang.length; i++) {
            t.tambahBarang(barang[i], qty[i]);
        }

        PembayaranTunai pembayaran = new PembayaranTunai(t.getTotalAkhir(), tunai);
        t.selesaikanTransaksi(pembayaran);

        System.out.println();
        System.out.println("Kasus       : " + nama);
        System.out.println("Rincian     : " + rincian(barang, qty));
        System.out.println("Subtotal    : Rp " + Struk.formatRupiah(t.getSubtotal()));
        System.out.println("Diskon 5%   : Rp " + Struk.formatRupiah(t.getDiskon()));
        System.out.println("Total       : Rp " + Struk.formatRupiah(t.getTotalAkhir()));
        System.out.println("Tunai       : Rp " + Struk.formatRupiah(tunai));
        System.out.println("Kembalian   : Rp " + Struk.formatRupiah(pembayaran.hitungKembalian()));
    }

    private static String rincian(Barang[] barang, int[] qty) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < barang.length; i++) {
            if (i > 0) sb.append(", ");
            sb.append(barang[i].getNamaBarang()).append(" ").append(qty[i]).append("x");
        }
        return sb.toString();
    }
}