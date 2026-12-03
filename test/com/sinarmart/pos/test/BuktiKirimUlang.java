package com.sinarmart.pos.test;

import com.sinarmart.pos.model.Barang;
import com.sinarmart.pos.model.PembayaranTunai;
import com.sinarmart.pos.model.Transaksi;
import com.sinarmart.pos.service.AntreanKirim;
import com.sinarmart.pos.service.LayananServer;

import java.util.List;

/**
 * Bukti bagian b: antrean terkirim saat online dan kirim ulang setelah
 * respons hilang tidak membuat transaksi ganda di Layanan Server.
 */
public class BuktiKirimUlang {
    public static void main(String[] args) {
        LayananServer server = new LayananServer();
        AntreanKirim antrean = new AntreanKirim();

        Barang beras = new Barang("BRG-001", "Beras 5 kg", "Sembako", "Karung",
            60000, 68000, 10, 2);
        Transaksi t = new Transaksi("TRX-20261203-0001", "Rina");
        t.tambahBarang(beras, 1);
        t.selesaikanTransaksi(new PembayaranTunai(t.getTotalAkhir(), 100000));

        System.out.println("========================================================");
        System.out.println(" BUKTI b. SAAT ONLINE + KIRIM ULANG (RESPONS HILANG)");
        System.out.println("========================================================");
        System.out.println("No Transaksi    : " + t.getIdTransaksi());
        System.out.println("Idempotency Key : " + t.getIdempotencyKey());
        System.out.println();

        server.setOnline(false);
        antrean.enqueue(t);
        System.out.println("[1] Mode OFFLINE - transaksi masuk antrean");
        System.out.println("    Antrean lokal       : " + antrean.getUkuranAntrean());
        System.out.println("    Data server         : " + server.getJumlahTransaksiDiterima());
        System.out.println("    Status kirim        : " + t.getStatusKirim());

        server.setOnline(true);
        int kirimPertama = antrean.prosesKirim(server);
        System.out.println();
        System.out.println("[2] Mode ONLINE - kirim pertama");
        System.out.println("    Terkirim            : " + kirimPertama);
        System.out.println("    Sisa antrean        : " + antrean.getUkuranAntrean());
        System.out.println("    Data server         : " + server.getJumlahTransaksiDiterima());
        System.out.println("    Status kirim        : " + t.getStatusKirim());

        // Server sudah menyimpan, tetapi respons dianggap hilang oleh kasir.
        // Status lokal dikembalikan ke MENUNGGU_KIRIM lalu dikirim ulang.
        t.setStatusKirim(Transaksi.StatusKirim.MENUNGGU_KIRIM);
        antrean.enqueue(t);
        System.out.println();
        System.out.println("[3] Simulasi RESPONS HILANG - antrean dikirim ulang");
        System.out.println("    Antrean lokal       : " + antrean.getUkuranAntrean());
        System.out.println("    Status kirim        : " + t.getStatusKirim());
        System.out.println("    Data server (lama)  : " + server.getJumlahTransaksiDiterima());

        int kirimUlang = antrean.prosesKirim(server);
        System.out.println();
        System.out.println("[4] Setelah kirim ulang");
        System.out.println("    Terkirim            : " + kirimUlang);
        System.out.println("    Sisa antrean        : " + antrean.getUkuranAntrean());
        System.out.println("    Status kirim        : " + t.getStatusKirim());
        System.out.println("    Data server         : " + server.getJumlahTransaksiDiterima()
            + "  <-- tetap 1, tidak bertambah");

        System.out.println();
        System.out.println("RIWAYAT LOKAL KASIR (setelah koneksi kembali):");
        List<Transaksi> lokal = List.of(t);
        for (Transaksi trx : lokal) {
            System.out.println("  " + trx.getIdTransaksi()
                + " | " + trx.getNamaKasir()
                + " | Rp " + trx.getTotalAkhir()
                + " | " + trx.getStatusKirim()
                + " | key=" + trx.getIdempotencyKey());
        }
        System.out.println("  Jumlah transaksi lokal: " + lokal.size());

        System.out.println();
        System.out.println("DATA LAYANAN SERVER (setelah kirim ulang):");
        for (Transaksi trx : server.getDaftarTransaksiServer()) {
            System.out.println("  " + trx.getIdTransaksi()
                + " | Rp " + trx.getTotalAkhir()
                + " | key=" + trx.getIdempotencyKey());
        }
        System.out.println("  Jumlah transaksi server: " + server.getJumlahTransaksiDiterima());

        if (server.getJumlahTransaksiDiterima() != 1) {
            throw new AssertionError("Server harus tetap berisi 1 transaksi");
        }
        System.out.println();
        System.out.println("KESIMPULAN: respons hilang -> kirim ulang -> server tetap 1 transaksi.");
        System.out.println("========================================================");
    }
}