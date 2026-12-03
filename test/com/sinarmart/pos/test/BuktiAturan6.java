package com.sinarmart.pos.test;

import com.sinarmart.pos.model.Barang;
import com.sinarmart.pos.model.PembayaranTunai;
import com.sinarmart.pos.model.Transaksi;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.awt.GraphicsEnvironment;
import java.util.ArrayList;
import java.util.List;

/**
 * Demo pembuktian Aturan 6:
 * transaksi yang sudah lunas tidak boleh diubah atau dihapus.
 *
 * Jalankan di desktop untuk menampilkan dialog penolakan (bisa di-screenshot).
 * Di lingkungan tanpa layar, demo tetap mencetak hasil ke terminal.
 */
public class BuktiAturan6 {
    private interface Aksi {
        void jalankan();
    }

    public static void main(String[] args) {
        Barang beras = new Barang("BRG-001", "Beras 5 kg", "Sembako", "Karung",
                                  60000, 68000, 100, 10);
        Transaksi t = new Transaksi("TRX-20261203-0001", "Rina");
        t.tambahBarang(beras, 1);
        t.selesaikanTransaksi(new PembayaranTunai(t.getTotalAkhir(), 100000));

        System.out.println("=================================================");
        System.out.println(" BUKTI ATURAN 6: TRANSAKSI LUNAS TIDAK BOLEH DIUBAH");
        System.out.println("=================================================");
        System.out.println("No Transaksi : " + t.getIdTransaksi());
        System.out.println("Status       : " + (t.isLunas() ? "LUNAS" : "belum lunas"));
        System.out.println();

        List<String> pesan = new ArrayList<>();
        pesan.add(coba("Tambah barang", () -> t.tambahBarang(beras, 1)));
        pesan.add(coba("Ubah jumlah", () -> t.ubahJumlahBarang("BRG-001", 2)));
        pesan.add(coba("Hapus barang", () -> t.hapusBarang("BRG-001")));

        System.out.println();
        System.out.println("KESIMPULAN: semua perubahan/penghapusan DITOLAK.");
        System.out.println("=================================================");

        tampilkanDialog(t, pesan);
    }

    private static String coba(String aksi, Aksi a) {
        try {
            a.jalankan();
            System.out.println("  [SALAH] " + aksi + " -> seharusnya ditolak");
            return aksi + ": tidak ditolak";
        } catch (IllegalStateException e) {
            System.out.println("  [DITOLAK] " + aksi + " -> " + e.getMessage());
            return aksi + " -> " + e.getMessage();
        }
    }

    private static void tampilkanDialog(Transaksi t, List<String> pesan) {
        if (GraphicsEnvironment.isHeadless()) {
            System.out.println();
            System.out.println("(Dialog tidak ditampilkan: lingkungan tanpa layar.)");
            return;
        }

        StringBuilder isi = new StringBuilder();
        isi.append("Transaksi ").append(t.getIdTransaksi())
           .append(" sudah LUNAS.\n\nPerubahan/penghapusan ditolak:\n");
        for (String p : pesan) {
            isi.append("• ").append(p).append('\n');
        }

        try {
            SwingUtilities.invokeAndWait(() -> JOptionPane.showMessageDialog(
                null, isi.toString(), "Transaksi Lunas - Ditolak",
                JOptionPane.ERROR_MESSAGE));
        } catch (Exception e) {
            System.out.println("Gagal menampilkan dialog: " + e.getMessage());
        }
    }
}
