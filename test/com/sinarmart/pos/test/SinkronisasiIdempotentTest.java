package com.sinarmart.pos.test;

import com.sinarmart.pos.model.Barang;
import com.sinarmart.pos.model.PembayaranTunai;
import com.sinarmart.pos.model.Transaksi;
import com.sinarmart.pos.service.AntreanKirim;
import com.sinarmart.pos.service.LayananServer;
import com.sinarmart.pos.service.SinkronisasiService;

public class SinkronisasiIdempotentTest {
    public void runAll() {
        TestRunner.test("Simulasi Offline: Transaksi lunas masuk ke AntreanKirim", () -> {
            LayananServer server = new LayananServer();
            server.setOnline(false); // Simulasi koneksi terputus

            AntreanKirim antrean = new AntreanKirim();
            SinkronisasiService sync = new SinkronisasiService(antrean, server, null, null);

            Barang b = new Barang("B-01", "Beras 5 kg", "Sembako", "Karung", 60000, 68000, 10, 2);
            Transaksi t = new Transaksi("TRX-20261205-0007", "Rina");
            t.tambahBarang(b, 1);
            t.selesaikanTransaksi(new PembayaranTunai(t.getTotalAkhir(), 70000));

            // Transaksi masuk antrean lokal
            antrean.enqueue(t);
            TestRunner.assertEquals(1, antrean.getUkuranAntrean(), 0, "Antrean lokal harus berisi 1 transaksi");
            TestRunner.assertEquals(Transaksi.StatusKirim.MENUNGGU_KIRIM, t.getStatusKirim(), "Status harus MENUNGGU_KIRIM");

            // Coba sinkronisasi saat offline
            int terkirim = sync.sinkronisasiSekarang();
            TestRunner.assertEquals(0, terkirim, 0, "Pengiriman saat offline harus gagal (0 terkirim)");
            TestRunner.assertEquals(1, antrean.getUkuranAntrean(), 0, "Transaksi tetap aman di dalam antrean");
            TestRunner.assertEquals(0, server.getJumlahTransaksiDiterima(), 0, "Server belum menerima data");
        });

        TestRunner.test("Solusi Bukti 1-2: Pengiriman ulang saat jaringan pulih TIDAK menimbulkan transaksi ganda di server", () -> {
            LayananServer server = new LayananServer();
            server.setOnline(false); // Putus koneksi

            AntreanKirim antrean = new AntreanKirim();

            Barang beras = new Barang("BRG-001", "Beras 5 kg", "Sembako", "Karung", 60000, 68000, 10, 2);
            Transaksi t = new Transaksi("TRX-20261205-0007", "Rina");
            t.tambahBarang(beras, 1);
            t.selesaikanTransaksi(new PembayaranTunai(t.getTotalAkhir(), 100000));
            antrean.enqueue(t);

            // Jaringan online kembali
            server.setOnline(true);

            // Pengiriman pertama
            int kirim1 = antrean.prosesKirim(server);
            TestRunner.assertEquals(1, kirim1, 0, "Kirim 1 harus berhasil mengirim 1 transaksi");
            TestRunner.assertEquals(Transaksi.StatusKirim.TERKIRIM, t.getStatusKirim(), "Status berubah menjadi TERKIRIM");
            TestRunner.assertEquals(1, server.getJumlahTransaksiDiterima(), 0, "Server memiliki tepat 1 transaksi");

            // Simulasi masalah Bukti 2: Jaringan mengulang pengiriman paket yang sama
            // LayananServer menerima kembali transaksi t dengan IdempotencyKey yang sama
            boolean hasilKirimUlang = server.terimaTransaksi(t);
            TestRunner.assertTrue(hasilKirimUlang, "Server harus mengonfirmasi kiriman ulang");

            // Verifikasi kunci solusi: server TIDAK menambah transaksi baru
            TestRunner.assertEquals(1, server.getJumlahTransaksiDiterima(), 0, 
                "JUMLAH TRANSAKSI DI SERVER HARUS TETAP 1 (Mencegah transaksi ganda Bukti 1-2)");
        });
    }
}
