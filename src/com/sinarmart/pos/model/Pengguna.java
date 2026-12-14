package com.sinarmart.pos.model;

/**
 * Akun pengguna aplikasi dengan peran kasir, admin gudang, pemilik, atau pemasok.
 * Kata sandi disimpan sebagai hash SHA-256, bukan teks biasa.
 */
public class Pengguna {
    private final String username;
    private final String nama;
    private final String kataSandiHash;
    private final Peran peran;
    private final boolean aktif;
    private final String idPemasok;

    public Pengguna(String username, String nama, String kataSandiHash) {
        this(username, nama, kataSandiHash, Peran.KASIR, true, null);
    }

    public Pengguna(String username, String nama, String kataSandiHash, Peran peran) {
        this(username, nama, kataSandiHash, peran, true, null);
    }

    public Pengguna(String username, String nama, String kataSandiHash, Peran peran, boolean aktif) {
        this(username, nama, kataSandiHash, peran, aktif, null);
    }

    public Pengguna(String username, String nama, String kataSandiHash, Peran peran,
                    boolean aktif, String idPemasok) {
        this.username = username;
        this.nama = nama;
        this.kataSandiHash = kataSandiHash;
        this.peran = peran != null ? peran : Peran.KASIR;
        this.aktif = aktif;
        this.idPemasok = idPemasok != null && !idPemasok.trim().isEmpty()
            ? idPemasok.trim() : null;
    }

    public String getUsername() { return username; }
    public String getNama() { return nama; }
    public String getKataSandiHash() { return kataSandiHash; }
    public Peran getPeran() { return peran; }
    public boolean isAktif() { return aktif; }

    /** ID pemasok pada tabel pemasok; hanya terisi untuk akun berperan PEMASOK. */
    public String getIdPemasok() { return idPemasok; }

    @Override
    public String toString() {
        return nama + " (" + username + ") - " + peran.getLabel();
    }
}
