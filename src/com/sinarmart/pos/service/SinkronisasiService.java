package com.sinarmart.pos.service;

import com.sinarmart.pos.model.Transaksi;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Service pengorkestrasi sinkronisasi transaksi offline ke server pusat.
 * Menyediakan listener untuk pembaruan status ke GUI kasir.
 */
public class SinkronisasiService {
    public interface SinkronisasiListener {
        void onSinkronisasiSelesai(int jumlahTerkirim, int sisaAntrean);
    }

    private final AntreanKirim antreanKirim;
    private final LayananServer server;
    private final File berkasTransaksiLokal;
    private final List<Transaksi> daftarTransaksiLokal;
    private final List<SinkronisasiListener> listeners;

    public SinkronisasiService(AntreanKirim antreanKirim, LayananServer server, 
                               List<Transaksi> daftarTransaksiLokal, File berkasTransaksiLokal) {
        this.antreanKirim = antreanKirim;
        this.server = server;
        this.daftarTransaksiLokal = daftarTransaksiLokal;
        this.berkasTransaksiLokal = berkasTransaksiLokal;
        this.listeners = new ArrayList<>();
    }

    public void addListener(SinkronisasiListener l) {
        listeners.add(l);
    }

    /**
     * Memicu sinkronisasi data antrean ke server.
     */
    public synchronized int sinkronisasiSekarang() {
        if (!server.isOnline()) {
            notifyListeners(0, antreanKirim.getUkuranAntrean());
            return 0;
        }

        int terkirim = antreanKirim.prosesKirim(server);
        if (terkirim > 0 && berkasTransaksiLokal != null) {
            try {
                PenyimpananLokal.simpanTransaksiLokal(berkasTransaksiLokal, daftarTransaksiLokal);
            } catch (Exception e) {
                System.err.println("Gagal menyimpan pembaruan status kirim ke transaksi_lokal.json: " + e.getMessage());
            }
        }

        notifyListeners(terkirim, antreanKirim.getUkuranAntrean());
        return terkirim;
    }

    private void notifyListeners(int terkirim, int sisa) {
        for (SinkronisasiListener l : listeners) {
            l.onSinkronisasiSelesai(terkirim, sisa);
        }
    }
}
