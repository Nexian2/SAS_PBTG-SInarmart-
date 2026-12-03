package com.sinarmart.pos.test;

import com.sinarmart.pos.model.Barang;
import com.sinarmart.pos.model.PembayaranTunai;
import com.sinarmart.pos.model.Transaksi;
import com.sinarmart.pos.service.AntreanKirim;
import com.sinarmart.pos.service.LayananServer;

/**
 * Demo pembuktian bagian b:
 * saat online, seluruh antrean terkirim ke Layanan Server.
 */
public class BuktiAntreanOnline {
    public static void main(String[] args) {
        LayananServer server = new LayananServer();
        AntreanKirim antrean = new AntreanKirim();

        System.out.println("=================================================");
        System.out.println(" BUKTI: SAAT ONLINE, ANTREAN TERKIRIM KE SERVER");
        System.out.println("=================================================");
        System.out.println();

        // Server dimatikan dulu supaya transaksi menumpuk di antrean.
        server.setOnline(false);

        Barang beras = new Barang("BRG-001", "Beras 5 kg", "Sembako", "Karung", 60000, 68000, 100, 10);
        Barang teh = new Barang("BRG-003", "Teh Botol", "Minuman", "Botol", 4000, 5000, 200, 10);

        Transaksi t1 = buatTransaksi("TRX-20261203-0001", "Rina", beras, 1);
        Transaksi t2 = buatTransaksi("TRX-20261203-0002", "Rina", teh, 3);
        Transaksi t3 = buatTransaksi("TRX-20261203-0003", "Budi", teh, 2);

        antrean.enqueue(t1);
        antrean.enqueue(t2);
        antrean.enqueue(t3);

        System.out.println("[1] Mode OFFLINE - transaksi baru masuk antrean");
        System.out.println("    Antrean             : " + antrean.getUkuranAntrean() + " transaksi");
        System.out.println("    Server menerima     : " + server.getJumlahTransaksiDiterima() + " transaksi");
        for (Transaksi t : antrean.getDaftarAntrean()) {
            System.out.println("      - " + t.getIdTransaksi() + "  status=" + t.getStatusKirim());
        }

        System.out.println();
        System.out.println("[2] Mode ONLINE - antrean diproses ke Layanan Server");
        server.setOnline(true);
        int terkirim = antrean.prosesKirim(server);

        System.out.println("    Terkirim            : " + terkirim + " transaksi");
        System.out.println("    Sisa antrean        : " + antrean.getUkuranAntrean() + " transaksi");
        System.out.println("    Server menerima     : " + server.getJumlahTransaksiDiterima() + " transaksi");
        for (Transaksi t : server.getDaftarTransaksiServer()) {
            System.out.println("      - " + t.getIdTransaksi() + "  status=" + t.getStatusKirim());
        }

        System.out.println();
        System.out.println("KESIMPULAN: begitu online, semua antrean terkirim dan");
        System.out.println("status berubah MENUNGGU_KIRIM -> TERKIRIM.");
        System.out.println("=================================================");
    }

    private static Transaksi buatTransaksi(String id, String kasir, Barang barang, int qty) {
        Transaksi t = new Transaksi(id, kasir);
        t.tambahBarang(barang, qty);
        t.selesaikanTransaksi(new PembayaranTunai(t.getTotalAkhir(), 500000));
        return t;
    }
}
