package com.sinarmart.pos.test;

import com.sinarmart.pos.model.Barang;
import com.sinarmart.pos.model.PembayaranTunai;
import com.sinarmart.pos.model.Transaksi;
import com.sinarmart.pos.service.AntreanKirim;
import com.sinarmart.pos.service.LayananServer;
import com.sinarmart.pos.service.SinkronisasiService;

import java.util.ArrayList;

public class SinkronisasiIdempotentTest {
    public void runAll() {
        TestRunner.test("Simulasi Offline: Transaksi lunas masuk AntreanKirim", () -> {
            LayananServer server = new LayananServer();
            server.setOnline(false);

            AntreanKirim antrean = new AntreanKirim();
            SinkronisasiService sync = new SinkronisasiService(antrean, server, new ArrayList<>());

            Barang b = new Barang("B-01", "Beras 5 kg", "Sembako", "Karung", 60000, 68000, 10, 2);
            Transaksi t = new Transaksi("TRX-20261205-0007", "Rina");
            t.tambahBarang(b, 1);
            t.selesaikanTransaksi(new PembayaranTunai(t.getTotalAkhir(), 70000));

            antrean.enqueue(t);
            TestRunner.assertEquals(1, antrean.getUkuranAntrean(), 0, "Ukuran antrean harus 1");
            TestRunner.assertEquals(Transaksi.StatusKirim.MENUNGGU_KIRIM, t.getStatusKirim(), "Status MENUNGGU_KIRIM");

            int terkirim = sync.sinkronisasiSekarang();
            TestRunner.assertEquals(0, terkirim, 0, "Terkirim harus 0 saat offline");
            TestRunner.assertEquals(1, antrean.getUkuranAntrean(), 0, "Antrean tidak boleh hilang");
            TestRunner.assertEquals(0, server.getJumlahTransaksiDiterima(), 0, "Server 0 transaksi");
        });

        TestRunner.test("Kirim ulang tidak menduplikasi transaksi di server", () -> {
            LayananServer server = new LayananServer();
            server.setOnline(false);

            AntreanKirim antrean = new AntreanKirim();

            Barang beras = new Barang("BRG-001", "Beras 5 kg", "Sembako", "Karung", 60000, 68000, 10, 2);
            Transaksi t = new Transaksi("TRX-20261205-0007", "Rina");
            t.tambahBarang(beras, 1);
            t.selesaikanTransaksi(new PembayaranTunai(t.getTotalAkhir(), 100000));
            antrean.enqueue(t);

            server.setOnline(true);

            int kirim1 = antrean.prosesKirim(server);
            TestRunner.assertEquals(1, kirim1, 0, "Kirim pertama berhasil");
            TestRunner.assertEquals(Transaksi.StatusKirim.TERKIRIM, t.getStatusKirim(), "Status TERKIRIM");
            TestRunner.assertEquals(1, server.getJumlahTransaksiDiterima(), 0, "Server punya 1 transaksi");

            boolean kirimUlang = server.terimaTransaksi(t);
            TestRunner.assertTrue(kirimUlang, "Server terima kirim ulang");
            TestRunner.assertEquals(1, server.getJumlahTransaksiDiterima(), 0, "Server harus tetap punya tepat 1 transaksi");
        });
    }
}
