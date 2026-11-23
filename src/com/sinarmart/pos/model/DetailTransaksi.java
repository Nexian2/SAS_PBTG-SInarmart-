package com.sinarmart.pos.model;

/**
 * Merepresentasikan baris item dalam suatu transaksi penjualan.
 */
public class DetailTransaksi {
    private Barang barang;
    private int jumlah;
    private double hargaSatuan;

    public DetailTransaksi(Barang barang, int jumlah) {
        if (barang == null) {
            throw new IllegalArgumentException("Barang tidak boleh null!");
        }
        if (jumlah <= 0) {
            throw new IllegalArgumentException("Jumlah barang harus minimal 1!");
        }
        this.barang = barang;
        this.jumlah = jumlah;
        this.hargaSatuan = barang.getHargaJual();
    }

    public DetailTransaksi(Barang barang, int jumlah, double hargaSatuan) {
        if (barang == null) {
            throw new IllegalArgumentException("Barang tidak boleh null!");
        }
        if (jumlah <= 0) {
            throw new IllegalArgumentException("Jumlah barang harus minimal 1!");
        }
        this.barang = barang;
        this.jumlah = jumlah;
        this.hargaSatuan = hargaSatuan;
    }

    public double getSubtotal() {
        return hargaSatuan * jumlah;
    }

    public Barang getBarang() { return barang; }
    public int getJumlah() { return jumlah; }
    public void setJumlah(int jumlah) {
        if (jumlah <= 0) {
            throw new IllegalArgumentException("Jumlah barang harus minimal 1!");
        }
        this.jumlah = jumlah;
    }
    public double getHargaSatuan() { return hargaSatuan; }
}
