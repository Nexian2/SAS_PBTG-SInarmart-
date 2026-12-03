package com.sinarmart.pos.model;

/**
 * Satu baris barang yang diretur. Kondisi menentukan apakah barang
 * kembali ke stok atau dicatat sebagai kerugian.
 */
public class DetailRetur {
    public enum Kondisi {
        BAIK,
        RUSAK
    }

    private final Barang barang;
    private final int jumlah;
    private final Kondisi kondisi;
    private final double hargaSatuan;

    public DetailRetur(Barang barang, int jumlah, Kondisi kondisi, double hargaSatuan) {
        if (barang == null) {
            throw new IllegalArgumentException("Barang tidak boleh kosong");
        }
        if (jumlah <= 0) {
            throw new IllegalArgumentException("Jumlah retur harus lebih dari 0");
        }
        if (hargaSatuan < 0) {
            throw new IllegalArgumentException("Harga satuan tidak boleh negatif");
        }
        this.barang = barang;
        this.jumlah = jumlah;
        this.kondisi = kondisi != null ? kondisi : Kondisi.BAIK;
        this.hargaSatuan = hargaSatuan;
    }

    public Barang getBarang() { return barang; }
    public int getJumlah() { return jumlah; }
    public Kondisi getKondisi() { return kondisi; }
    public double getHargaSatuan() { return hargaSatuan; }
    public double getSubtotal() { return hargaSatuan * jumlah; }
    public double getKerugian() {
        return kondisi == Kondisi.RUSAK ? barang.getHargaBeli() * jumlah : 0;
    }
}