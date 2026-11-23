package com.sinarmart.pos.model;

public class PembayaranNonTunai extends Pembayaran {
    private String tipe;
    private String nomorReferensi;

    public PembayaranNonTunai(String tipe, double totalHarusDibayar, String nomorReferensi) {
        super(totalHarusDibayar, totalHarusDibayar);
        this.tipe = tipe;
        this.nomorReferensi = (nomorReferensi != null && !nomorReferensi.trim().isEmpty()) 
                                ? nomorReferensi 
                                : "REF-" + System.currentTimeMillis();
    }

    @Override
    public boolean validasi() {
        return jumlahBayar >= totalHarusDibayar && nomorReferensi != null && !nomorReferensi.trim().isEmpty();
    }

    @Override
    public double hitungKembalian() {
        return 0.0;
    }

    @Override
    public String getMetode() {
        return tipe;
    }

    public String getNomorReferensi() {
        return nomorReferensi;
    }
}
