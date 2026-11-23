package com.sinarmart.pos.service;

import com.sinarmart.pos.model.Transaksi;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

/**
 * Pengelola antrean transaksi offline yang menunggu pengiriman ke server.
 * Saat koneksi pulih, antrean dikirim secara berurutan (FIFO).
 */
public class AntreanKirim {
    private final Queue<Transaksi> antrean;

    public AntreanKirim() {
        this.antrean = new LinkedList<>();
    }

    public synchronized void enqueue(Transaksi transaksi) {
        if (transaksi == null) return;
        if (!antrean.contains(transaksi) && transaksi.getStatusKirim() == Transaksi.StatusKirim.MENUNGGU_KIRIM) {
            antrean.offer(transaksi);
        }
    }

    public synchronized int getUkuranAntrean() {
        return antrean.size();
    }

    public synchronized List<Transaksi> getDaftarAntrean() {
        return Collections.unmodifiableList(new ArrayList<>(antrean));
    }

    /**
     * Mengirim seluruh transaksi dalam antrean ke LayananServer.
     * @return jumlah transaksi yang sukses terkirim.
     */
    public synchronized int prosesKirim(LayananServer server) {
        if (server == null || !server.isOnline()) {
            return 0; // Jaringan offline, pengiriman ditunda
        }

        int terkirim = 0;
        List<Transaksi> gagal = new ArrayList<>();

        while (!antrean.isEmpty()) {
            Transaksi t = antrean.poll();
            boolean sukses = server.terimaTransaksi(t);
            if (sukses) {
                t.setStatusKirim(Transaksi.StatusKirim.TERKIRIM);
                terkirim++;
            } else {
                gagal.add(t);
                break; // Hentikan jika terjadi kegagalan jaringan di tengah jalan
            }
        }

        // Kembalikan transaksi yang gagal ke antrean
        for (Transaksi t : gagal) {
            antrean.offer(t);
        }

        return terkirim;
    }
}
