package com.sinarmart.pos.model;

/**
 * Satu baris barang pada pesanan pembelian ke pemasok.
 */
public class DetailPesanan {
    private final Barang barang;
    private int jumlah;
    private int jumlahDiterima;
    private final double hargaBeli;

    public DetailPesanan(Barang barang, int jumlah, double hargaBeli) {
        this(barang, jumlah, 0, hargaBeli);
    }

    public DetailPesanan(Barang barang, int jumlah, int jumlahDiterima, double hargaBeli) {
        if (barang == null) {
            throw new IllegalArgumentException("Barang tidak boleh kosong");
        }
        if (jumlah <= 0) {
            throw new IllegalArgumentException("Jumlah pesanan harus lebih dari 0");
        }
        if (hargaBeli < 0) {
            throw new IllegalArgumentException("Harga beli tidak boleh negatif");
        }
        this.barang = barang;
        this.jumlah = jumlah;
        this.jumlahDiterima = Math.max(0, Math.min(jumlahDiterima, jumlah));
        this.hargaBeli = hargaBeli;
    }

    public Barang getBarang() { return barang; }
    public int getJumlah() { return jumlah; }
    public int getJumlahDiterima() { return jumlahDiterima; }
    public void setJumlahDiterima(int jumlahDiterima) {
        if (jumlahDiterima < 0 || jumlahDiterima > jumlah) {
            throw new IllegalArgumentException("Jumlah diterima harus antara 0 dan jumlah pesanan");
        }
        this.jumlahDiterima = jumlahDiterima;
    }
    public double getHargaBeli() { return hargaBeli; }
    public double getSubtotal() { return hargaBeli * jumlah; }
    public double getSubtotalDiterima() { return hargaBeli * jumlahDiterima; }
}