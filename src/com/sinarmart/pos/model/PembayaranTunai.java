package com.sinarmart.pos.model;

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
            throw new IllegalStateException("Uang tunai kurang");
        }
        return jumlahBayar - totalHarusDibayar;
    }

    @Override
    public String getMetode() {
        return "Tunai";
    }
}
