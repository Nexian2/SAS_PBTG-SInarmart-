package com.sinarmart.pos.model;

public abstract class Pembayaran {
    protected double totalHarusDibayar;
    protected double jumlahBayar;

    public Pembayaran(double totalHarusDibayar, double jumlahBayar) {
        this.totalHarusDibayar = totalHarusDibayar;
        this.jumlahBayar = jumlahBayar;
    }

    public abstract boolean validasi();
    public abstract double hitungKembalian();
    public abstract String getMetode();

    public double getTotalHarusDibayar() { return totalHarusDibayar; }
    public double getJumlahBayar() { return jumlahBayar; }
}
