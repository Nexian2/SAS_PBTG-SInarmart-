package com.sinarmart.pos.model;

public class Barang {
    private String kodeBarang;
    private String namaBarang;
    private String kategori;
    private String satuan;
    private double hargaBeli;
    private double hargaJual;
    private int stok;
    private int stokMinimum;
    private boolean aktif;

    public Barang(String kodeBarang, String namaBarang, String kategori, String satuan, 
                  double hargaBeli, double hargaJual, int stok, int stokMinimum) {
        if (hargaJual < hargaBeli) {
            throw new IllegalArgumentException("Harga jual tidak boleh lebih rendah dari harga beli");
        }
        this.kodeBarang = kodeBarang;
        this.namaBarang = namaBarang;
        this.kategori = kategori;
        this.satuan = satuan;
        this.hargaBeli = hargaBeli;
        this.hargaJual = hargaJual;
        this.stok = Math.max(0, stok);
        this.stokMinimum = Math.max(0, stokMinimum);
        this.aktif = true;
    }

    public synchronized boolean kurangiStok(int qty) {
        if (qty <= 0) {
            throw new IllegalArgumentException("Jumlah harus lebih dari 0");
        }
        if (this.stok < qty) {
            return false;
        }
        this.stok -= qty;
        return true;
    }

    public synchronized void tambahStok(int qty) {
        if (qty <= 0) {
            throw new IllegalArgumentException("Jumlah harus lebih dari 0");
        }
        this.stok += qty;
    }

    public boolean isStokMenipis() {
        return this.stok <= this.stokMinimum;
    }

    public String getKodeBarang() { return kodeBarang; }
    public String getNamaBarang() { return namaBarang; }
    public void setNamaBarang(String namaBarang) { this.namaBarang = namaBarang; }
    public String getKategori() { return kategori; }
    public void setKategori(String kategori) { this.kategori = kategori; }
    public String getSatuan() { return satuan; }
    public void setSatuan(String satuan) { this.satuan = satuan; }
    public double getHargaBeli() { return hargaBeli; }
    public void setHargaBeli(double hargaBeli) {
        if (hargaBeli < 0) {
            throw new IllegalArgumentException("Harga beli tidak boleh negatif");
        }
        if (this.hargaJual < hargaBeli) {
            throw new IllegalArgumentException("Harga jual tidak boleh lebih rendah dari harga beli");
        }
        this.hargaBeli = hargaBeli;
    }
    public double getHargaJual() { return hargaJual; }
    public void setHargaJual(double hargaJual) {
        if (hargaJual < this.hargaBeli) {
            throw new IllegalArgumentException("Harga jual tidak boleh lebih rendah dari harga beli");
        }
        this.hargaJual = hargaJual;
    }
    /**
     * Memperbarui harga beli dan harga jual sekaligus secara atomik.
     */
    public synchronized void perbaruiHarga(double hargaBeli, double hargaJual) {
        if (hargaBeli < 0 || hargaJual < 0) {
            throw new IllegalArgumentException("Harga tidak boleh negatif");
        }
        if (hargaJual < hargaBeli) {
            throw new IllegalArgumentException("Harga jual tidak boleh lebih rendah dari harga beli");
        }
        this.hargaBeli = hargaBeli;
        this.hargaJual = hargaJual;
    }
    public int getStok() { return stok; }
    /**
     * Menyesuaikan stok langsung untuk keperluan stock opname admin gudang.
     */
    public synchronized void sesuaikanStok(int stokBaru) {
        if (stokBaru < 0) {
            throw new IllegalArgumentException("Stok tidak boleh negatif");
        }
        this.stok = stokBaru;
    }
    public int getStokMinimum() { return stokMinimum; }
    public void setStokMinimum(int stokMinimum) { this.stokMinimum = stokMinimum; }
    public boolean isAktif() { return aktif; }
    public void setAktif(boolean aktif) { this.aktif = aktif; }

    @Override
    public String toString() {
        return namaBarang + " (" + kodeBarang + ")";
    }
}
