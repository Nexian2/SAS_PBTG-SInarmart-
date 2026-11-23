package com.sinarmart.pos.model;

/**
 * Pembayaran non-tunai (QRIS / Transfer Bank).
 * Pada non-tunai, nominal bayar harus pas (kembalian = 0), dan disertakan nomor referensi.
 */
public class PembayaranNonTunai extends Pembayaran {
    private String tipe; // "QRIS" atau "Transfer"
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
