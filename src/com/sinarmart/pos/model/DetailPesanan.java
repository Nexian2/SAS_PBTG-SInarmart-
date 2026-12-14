package com.sinarmart.pos.model;

/**
 * Satu baris barang pada pesanan pembelian ke pemasok. Mencatat jumlah yang
 * dipesan, jumlah fisik yang diterima dengan kondisi baik, serta jumlah yang
 * rusak dan menunggu verifikasi pemilik.
 */
public class DetailPesanan {
    private final Barang barang;
    private int jumlah;
    private int jumlahDiterima;
    private int jumlahRusak;
    private boolean rusakDiverifikasi;
    private final double hargaBeli;

    public DetailPesanan(Barang barang, int jumlah, double hargaBeli) {
        this(barang, jumlah, 0, hargaBeli);
    }

    public DetailPesanan(Barang barang, int jumlah, int jumlahDiterima, double hargaBeli) {
        this(barang, jumlah, jumlahDiterima, 0, false, hargaBeli);
    }

    public DetailPesanan(Barang barang, int jumlah, int jumlahDiterima, int jumlahRusak,
                         boolean rusakDiverifikasi, double hargaBeli) {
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
        this.jumlahRusak = Math.max(0, Math.min(jumlahRusak, this.jumlahDiterima));
        this.rusakDiverifikasi = rusakDiverifikasi;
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

    public int getJumlahRusak() { return jumlahRusak; }

    public void setJumlahRusak(int jumlahRusak) {
        if (jumlahRusak < 0 || jumlahRusak > jumlah) {
            throw new IllegalArgumentException("Jumlah rusak harus antara 0 dan jumlah pesanan");
        }
        this.jumlahRusak = jumlahRusak;
    }

    public boolean isRusakDiverifikasi() { return rusakDiverifikasi; }

    public void verifikasiRusak() { this.rusakDiverifikasi = true; }

    public double getHargaBeli() { return hargaBeli; }
    public double getSubtotal() { return hargaBeli * jumlah; }
    public double getSubtotalDiterima() { return hargaBeli * jumlahDiterima; }
}