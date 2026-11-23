package com.sinarmart.pos.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Entitas Transaksi Penjualan.
 * Mengimplementasikan aturan bisnis:
 * 2. Transaksi tidak dapat disimpan jika stok barang tidak mencukupi.
 * 3. Diskon 5% hanya berlaku untuk total belanja di atas Rp100.000 (tepat Rp100.000 tidak diskon).
 * 5. Nomor transaksi dibuat otomatis dan berurutan: TRX-yyyymmdd-nnnn.
 * 6. Transaksi yang sudah lunas tidak boleh diubah atau dihapus (immutable).
 * Kunci unik (Idempotency Key) dibuat sekali saat objek transaksi diinisiasi.
 */
public class Transaksi {
    public enum StatusKirim {
        MENUNGGU_KIRIM,
        TERKIRIM
    }

    private final String idTransaksi;
    private final String idempotencyKey;
    private final LocalDateTime waktuTransaksi;
    private final String namaKasir;
    private final List<DetailTransaksi> daftarDetail;

    private double subtotal;
    private double diskon;
    private double totalAkhir;
    private boolean lunas;
    private Pembayaran pembayaran;
    private StatusKirim statusKirim;

    public Transaksi(String idTransaksi, String namaKasir) {
        this.idTransaksi = idTransaksi;
        this.idempotencyKey = UUID.randomUUID().toString();
        this.waktuTransaksi = LocalDateTime.now();
        this.namaKasir = namaKasir != null ? namaKasir : "Kasir";
        this.daftarDetail = new ArrayList<>();
        this.subtotal = 0.0;
        this.diskon = 0.0;
        this.totalAkhir = 0.0;
        this.lunas = false;
        this.statusKirim = StatusKirim.MENUNGGU_KIRIM;
    }

    // Konstruktor fleksibel untuk pemulihan dari berkas JSON
    public Transaksi(String idTransaksi, String idempotencyKey, LocalDateTime waktuTransaksi, 
                     String namaKasir, StatusKirim statusKirim) {
        this.idTransaksi = idTransaksi;
        this.idempotencyKey = idempotencyKey != null ? idempotencyKey : UUID.randomUUID().toString();
        this.waktuTransaksi = waktuTransaksi != null ? waktuTransaksi : LocalDateTime.now();
        this.namaKasir = namaKasir != null ? namaKasir : "Kasir";
        this.daftarDetail = new ArrayList<>();
        this.subtotal = 0.0;
        this.diskon = 0.0;
        this.totalAkhir = 0.0;
        this.lunas = false;
        this.statusKirim = statusKirim != null ? statusKirim : StatusKirim.MENUNGGU_KIRIM;
    }

    public synchronized void tambahBarang(Barang barang, int jumlah) {
        if (lunas) {
            throw new IllegalStateException("Transaksi yang sudah lunas tidak boleh diubah!");
        }
        if (barang == null) {
            throw new IllegalArgumentException("Barang tidak boleh null!");
        }
        if (jumlah <= 0) {
            throw new IllegalArgumentException("Jumlah harus lebih dari 0!");
        }

        // Cek apakah barang sudah ada di keranjang
        for (DetailTransaksi d : daftarDetail) {
            if (d.getBarang().getKodeBarang().equals(barang.getKodeBarang())) {
                int totalPermintaan = d.getJumlah() + jumlah;
                if (barang.getStok() < totalPermintaan) {
                    throw new IllegalStateException("Stok tidak mencukupi untuk " + barang.getNamaBarang() + 
                                                    "! (Tersedia: " + barang.getStok() + ", Diminta: " + totalPermintaan + ")");
                }
                d.setJumlah(totalPermintaan);
                hitungTotal();
                return;
            }
        }

        // Jika belum ada
        if (barang.getStok() < jumlah) {
            throw new IllegalStateException("Stok tidak mencukupi untuk " + barang.getNamaBarang() + 
                                            "! (Tersedia: " + barang.getStok() + ", Diminta: " + jumlah + ")");
        }
        daftarDetail.add(new DetailTransaksi(barang, jumlah));
        hitungTotal();
    }

    public synchronized void ubahJumlahBarang(String kodeBarang, int jumlahBaru) {
        if (lunas) {
            throw new IllegalStateException("Transaksi yang sudah lunas tidak boleh diubah!");
        }
        if (jumlahBaru <= 0) {
            hapusBarang(kodeBarang);
            return;
        }

        for (DetailTransaksi d : daftarDetail) {
            if (d.getBarang().getKodeBarang().equals(kodeBarang)) {
                if (d.getBarang().getStok() < jumlahBaru) {
                    throw new IllegalStateException("Stok tidak mencukupi untuk " + d.getBarang().getNamaBarang() + 
                                                    "! (Tersedia: " + d.getBarang().getStok() + ", Diminta: " + jumlahBaru + ")");
                }
                d.setJumlah(jumlahBaru);
                hitungTotal();
                return;
            }
        }
    }

    public synchronized void hapusBarang(String kodeBarang) {
        if (lunas) {
            throw new IllegalStateException("Transaksi yang sudah lunas tidak boleh diubah!");
        }
        daftarDetail.removeIf(d -> d.getBarang().getKodeBarang().equals(kodeBarang));
        hitungTotal();
    }

    public void hitungTotal() {
        this.subtotal = 0.0;
        for (DetailTransaksi d : daftarDetail) {
            this.subtotal += d.getSubtotal();
        }

        // Aturan 3: Diskon 5% hanya berlaku untuk total belanja DI ATAS Rp100.000
        // (tepat Rp100.000 tidak diskon)
        if (this.subtotal > 100000.0) {
            this.diskon = this.subtotal * 0.05;
        } else {
            this.diskon = 0.0;
        }

        this.totalAkhir = this.subtotal - this.diskon;
    }

    /**
     * Memproses pelunasan transaksi.
     * Mengurangi stok barang fisik dan mengunci transaksi (immutable).
     */
    public synchronized void selesaikanTransaksi(Pembayaran pembayaran) {
        if (lunas) {
            throw new IllegalStateException("Transaksi sudah berstatus lunas!");
        }
        if (daftarDetail.isEmpty()) {
            throw new IllegalStateException("Keranjang belanja kosong!");
        }
        if (pembayaran == null) {
            throw new IllegalArgumentException("Objek pembayaran tidak boleh null!");
        }

        hitungTotal();

        if (!pembayaran.validasi()) {
            throw new IllegalStateException("Nominal pembayaran tidak valid atau kurang dari total belanja!");
        }

        // Validasi ketersediaan stok sekali lagi sebelum potong
        for (DetailTransaksi d : daftarDetail) {
            if (d.getBarang().getStok() < d.getJumlah()) {
                throw new IllegalStateException("Gagal memproses pembayaran: Stok " + 
                                                d.getBarang().getNamaBarang() + " tidak mencukupi!");
            }
        }

        // Potong stok barang
        for (DetailTransaksi d : daftarDetail) {
            boolean berhasil = d.getBarang().kurangiStok(d.getJumlah());
            if (!berhasil) {
                throw new IllegalStateException("Gagal mengurangi stok untuk " + d.getBarang().getNamaBarang());
            }
        }

        this.pembayaran = pembayaran;
        this.lunas = true;
    }

    // Getters
    public String getIdTransaksi() { return idTransaksi; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public LocalDateTime getWaktuTransaksi() { return waktuTransaksi; }
    public String getNamaKasir() { return namaKasir; }
    public List<DetailTransaksi> getDaftarDetail() { return Collections.unmodifiableList(daftarDetail); }
    public double getSubtotal() { return subtotal; }
    public double getDiskon() { return diskon; }
    public double getTotalAkhir() { return totalAkhir; }
    public boolean isLunas() { return lunas; }
    public Pembayaran getPembayaran() { return pembayaran; }
    public StatusKirim getStatusKirim() { return statusKirim; }
    public void setStatusKirim(StatusKirim statusKirim) { this.statusKirim = statusKirim; }
}
