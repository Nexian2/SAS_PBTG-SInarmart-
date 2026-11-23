package com.sinarmart.pos.service;

import com.sinarmart.pos.model.Transaksi;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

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

    public synchronized int prosesKirim(LayananServer server) {
        if (server == null || !server.isOnline()) {
            return 0;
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
                break;
            }
        }

        for (Transaksi t : gagal) {
            antrean.offer(t);
        }

        return terkirim;
    }
}
