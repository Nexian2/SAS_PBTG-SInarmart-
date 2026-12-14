package com.sinarmart.pos.model;

/**
 * Satu baris barang pada transaksi penjualan. Harga jual dan harga beli
 * disalin saat transaksi terjadi agar riwayat dan laba tidak berubah ketika
 * harga barang diperbarui di kemudian hari.
 */
public class DetailTransaksi {
    private Barang barang;
    private int jumlah;
    private double hargaSatuan;
    private double hargaBeli;

    public DetailTransaksi(Barang barang, int jumlah) {
        this(barang, jumlah, barang != null ? barang.getHargaJual() : 0,
            barang != null ? barang.getHargaBeli() : 0);
    }

    public DetailTransaksi(Barang barang, int jumlah, double hargaSatuan) {
        this(barang, jumlah, hargaSatuan, barang != null ? barang.getHargaBeli() : 0);
    }

    public DetailTransaksi(Barang barang, int jumlah, double hargaSatuan, double hargaBeli) {
        if (barang == null) {
            throw new IllegalArgumentException("Barang tidak boleh kosong");
        }
        if (jumlah <= 0) {
            throw new IllegalArgumentException("Jumlah minimal 1");
        }
        this.barang = barang;
        this.jumlah = jumlah;
        this.hargaSatuan = hargaSatuan;
        this.hargaBeli = Math.max(0, hargaBeli);
    }

    public double getSubtotal() {
        return hargaSatuan * jumlah;
    }

    public Barang getBarang() { return barang; }
    public int getJumlah() { return jumlah; }
    public void setJumlah(int jumlah) {
        if (jumlah <= 0) {
            throw new IllegalArgumentException("Jumlah minimal 1");
        }
        this.jumlah = jumlah;
    }
    public double getHargaSatuan() { return hargaSatuan; }
    public double getHargaBeli() { return hargaBeli; }
}