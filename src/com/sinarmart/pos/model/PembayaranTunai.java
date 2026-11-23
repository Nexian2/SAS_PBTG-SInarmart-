package com.sinarmart.pos.model;

/**
 * Pembayaran menggunakan uang fisik / tunai.
 * Sesuai aturan 4: Pembayaran tunai kurang dari total belanja ditolak;
 * kelebihan dikembalikan sebagai kembalian.
 */
public class PembayaranTunai extends Pembayaran {

    public PembayaranTunai(double totalHarusDibayar, double jumlahBayar) {
        super(totalHarusDibayar, jumlahBayar);
    }

    @Override
    public boolean validasi() {
        return jumlahBayar >= totalHarusDibayar;
    }

    @Override
    public double hitungKembalian() {
        if (!validasi()) {
            throw new IllegalStateException("Nominal uang tunai kurang dari total belanja!");
        }
        return jumlahBayar - totalHarusDibayar;
    }

    @Override
    public String getMetode() {
        return "Tunai";
    }
}
