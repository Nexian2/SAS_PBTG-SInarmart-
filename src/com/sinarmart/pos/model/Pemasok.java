package com.sinarmart.pos.model;

/**
 * Pemasok yang mengirim barang pada proses pengadaan (P2).
 */
public class Pemasok {
    private final String idPemasok;
    private String nama;
    private String telepon;
    private String alamat;
    private boolean aktif;

    public Pemasok(String idPemasok, String nama, String telepon, String alamat) {
        this.idPemasok = idPemasok;
        this.nama = nama;
        this.telepon = telepon;
        this.alamat = alamat;
        this.aktif = true;
    }

    public static Pemasok pulihkan(String idPemasok, String nama, String telepon,
                                   String alamat, boolean aktif) {
        Pemasok p = new Pemasok(idPemasok, nama, telepon, alamat);
        p.aktif = aktif;
        return p;
    }

    public String getIdPemasok() { return idPemasok; }
    public String getNama() { return nama; }
    public void setNama(String nama) { this.nama = nama; }
    public String getTelepon() { return telepon; }
    public void setTelepon(String telepon) { this.telepon = telepon; }
    public String getAlamat() { return alamat; }
    public void setAlamat(String alamat) { this.alamat = alamat; }
    public boolean isAktif() { return aktif; }
    public void setAktif(boolean aktif) { this.aktif = aktif; }

    @Override
    public String toString() {
        return nama + (aktif ? "" : " (nonaktif)");
    }
}