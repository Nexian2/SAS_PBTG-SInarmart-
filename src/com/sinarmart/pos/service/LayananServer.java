package com.sinarmart.pos.service;

import com.sinarmart.pos.model.Transaksi;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Simulasi Layanan Server Pusat Toko Sinar Mart.
 * Sesuai Tugas 1 & Tugas 4:
 * - Dapat dihidupkan/dimatikan (simulasi online/offline).
 * - Menerapkan deduplikasi Idempotency Key: server mengabaikan kunci yang
 *   sudah pernah diterima, sehingga pengiriman ulang tidak menimbulkan transaksi ganda.
 */
public class LayananServer {
    private boolean online;
    // Map idempotencyKey -> Transaksi untuk mencegah duplikasi
    private final Map<String, Transaksi> databaseServerByIdempotency;
    // Daftar transaksi yang tersimpan di server
    private final List<Transaksi> daftarTransaksiServer;

    public LayananServer() {
        this.online = true;
        this.databaseServerByIdempotency = new LinkedHashMap<>();
        this.daftarTransaksiServer = new ArrayList<>();
    }

    /**
     * Menerima transaksi dari kasir.
     * @return true jika berhasil (atau sudah pernah diterima sebelumnya), false jika offline.
     */
    public synchronized boolean terimaTransaksi(Transaksi transaksi) {
        if (!online) {
            return false; // Jaringan putus / server offline
        }
        if (transaksi == null) {
            throw new IllegalArgumentException("Transaksi tidak boleh null!");
        }

        String key = transaksi.getIdempotencyKey();
        if (databaseServerByIdempotency.containsKey(key)) {
            // Idempotent: Kunci sudah pernah diterima sebelumnya!
            // Server mengabaikan penambahan baru agar tidak terjadi transaksi ganda (Bukti 1–2).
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
