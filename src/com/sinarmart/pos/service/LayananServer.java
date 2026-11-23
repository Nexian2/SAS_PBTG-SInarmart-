package com.sinarmart.pos.service;

import com.sinarmart.pos.model.Transaksi;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class LayananServer {
    private boolean online;
    private final Map<String, Transaksi> databaseServerByIdempotency;
    private final List<Transaksi> daftarTransaksiServer;

    public LayananServer() {
        this.online = true;
        this.databaseServerByIdempotency = new LinkedHashMap<>();
        this.daftarTransaksiServer = new ArrayList<>();
    }

    public synchronized boolean terimaTransaksi(Transaksi transaksi) {
        if (!online) {
            return false;
        }
        if (transaksi == null) {
            throw new IllegalArgumentException("Transaksi tidak boleh kosong");
        }

        String key = transaksi.getIdempotencyKey();
        if (databaseServerByIdempotency.containsKey(key)) {
            return true;
        }

        databaseServerByIdempotency.put(key, transaksi);
        daftarTransaksiServer.add(transaksi);
        return true;
    }

    public synchronized boolean isOnline() {
        return online;
    }

    public synchronized void setOnline(boolean online) {
        this.online = online;
    }

    public synchronized int getJumlahTransaksiDiterima() {
        return daftarTransaksiServer.size();
    }

    public synchronized List<Transaksi> getDaftarTransaksiServer() {
        return Collections.unmodifiableList(new ArrayList<>(daftarTransaksiServer));
    }

    public synchronized void resetServer() {
        databaseServerByIdempotency.clear();
        daftarTransaksiServer.clear();
    }
}
