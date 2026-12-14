package com.sinarmart.pos.model;

/**
 * Peran pengguna aplikasi Sinar Mart.
 * Hak akses diatur di MainFrame berdasarkan peran ini.
 */
public enum Peran {
    KASIR("Kasir"),
    ADMIN_GUDANG("Admin Gudang"),
    PEMILIK("Pemilik"),
    PEMASOK("Pemasok");

    private final String label;

    Peran(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean bolehJual() {
        return this == KASIR || this == PEMILIK;
    }

    public boolean bolehKelolaBarang() {
        return this == ADMIN_GUDANG || this == PEMILIK;
    }

    public boolean bolehLihatLaporan() {
        return this == PEMILIK;
    }

    /** Pemasok hanya boleh membuka panel pesanan miliknya sendiri. */
    public boolean bolehLihatPesananSendiri() {
        return this == PEMASOK;
    }

    public static Peran dari(String teks) {
        if (teks == null || teks.trim().isEmpty()) {
            return KASIR;
        }
        try {
            return Peran.valueOf(teks.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return KASIR;
        }
    }
}