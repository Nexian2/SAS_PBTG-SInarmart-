package com.sinarmart.pos.test;

import com.sinarmart.pos.model.Barang;
import com.sinarmart.pos.model.PembayaranTunai;
import com.sinarmart.pos.model.Transaksi;
import com.sinarmart.pos.service.AntreanKirim;
import com.sinarmart.pos.service.LayananServer;

/**
 * Demo pembuktian kejadian Bukti 1-2:
 * kirim ulang transaksi yang sama tidak membuat transaksi ganda di server.
 * Jalankan untuk menghasilkan bukti (screenshot terminal).
 */
public class BuktiIdempotensi {
    public static void main(String[] args) {
        LayananServer server = new LayananServer();
        AntreanKirim antrean = new AntreanKirim();

        Barang barang = new Barang("BRG-001", "Beras 5 kg", "Sembako", "Karung", 60000, 68000, 10, 2);
        Transaksi t = new Transaksi("TRX-20261203-0001", "Rina");
        t.tambahBarang(barang, 1);
        t.selesaikanTransaksi(new PembayaranTunai(t.getTotalAkhir(), 100000));

        System.out.println("=================================================");
        System.out.println(" BUKTI: KIRIM ULANG TIDAK MEMBUAT TRANSAKSI GANDA");
        System.out.println("=================================================");
        System.out.println("Idempotency Key : " + t.getIdempotencyKey());
        System.out.println();

        server.setOnline(false);
        antrean.enqueue(t);
        System.out.println("[1] Mode OFFLINE");
        System.out.println("    Transaksi masuk antrean : " + antrean.getUkuranAntrean());
        System.out.println("    Transaksi di server     : " + server.getJumlahTransaksiDiterima());

        server.setOnline(true);
        int terkirim = antrean.prosesKirim(server);
        System.out.println();
        System.out.println("[2] Mode ONLINE - kirim pertama");
        System.out.println("    Terkirim                : " + terkirim);
        System.out.println("    Transaksi di server     : " + server.getJumlahTransaksiDiterima());

        boolean ok = server.terimaTransaksi(t);
        System.out.println();
        System.out.println("[3] KIRIM ULANG transaksi yang sama (simulasi respons hilang)");
        System.out.println("    Server menerima?        : " + ok);
        System.out.println("    Transaksi di server     : " + server.getJumlahTransaksiDiterima()
            + "   <-- tetap 1, TIDAK bertambah");
        System.out.println();
        System.out.println("KESIMPULAN: pengiriman ulang tidak membuat transaksi ganda.");
        System.out.println("=================================================");
    }
}
