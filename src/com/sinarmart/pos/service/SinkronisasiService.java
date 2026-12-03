package com.sinarmart.pos.service;

import com.sinarmart.pos.model.Transaksi;

import java.util.ArrayList;
import java.util.List;

public class SinkronisasiService {
    public interface SinkronisasiListener {
        void onSinkronisasiSelesai(int jumlahTerkirim, int sisaAntrean);
    }

    private final AntreanKirim antreanKirim;
    private final LayananServer server;
    private final List<Transaksi> daftarTransaksiLokal;
    private final List<SinkronisasiListener> listeners;

    public SinkronisasiService(AntreanKirim antreanKirim, LayananServer server,
                               List<Transaksi> daftarTransaksiLokal) {
        this.antreanKirim = antreanKirim;
        this.server = server;
        this.daftarTransaksiLokal = daftarTransaksiLokal;
        this.listeners = new ArrayList<>();
    }

    public void addListener(SinkronisasiListener l) {
        listeners.add(l);
    }

    public synchronized int sinkronisasiSekarang() {
        if (!server.isOnline()) {
            notifyListeners(0, antreanKirim.getUkuranAntrean());
            return 0;
        }

        int terkirim = antreanKirim.prosesKirim(server);
        if (terkirim > 0) {
            try {
                DatabaseLokal.simpanTransaksi(daftarTransaksiLokal);
            } catch (Exception e) {
                System.err.println("Gagal menyimpan pembaruan transaksi: " + e.getMessage());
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
