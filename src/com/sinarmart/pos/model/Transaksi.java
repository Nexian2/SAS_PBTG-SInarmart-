package com.sinarmart.pos.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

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

    // Penandaan "diduga duplikat" (Bukti Kejadian 2). Penandaan hanya
    // menambah metadata dan jejak audit; nominal transaksi tidak berubah.
    private boolean didugaDuplikat;
    private String alasanDuplikat = "";
    private String jejakDuplikat = "";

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

    public static Transaksi pulihkan(String idTransaksi, String idempotencyKey,
                                     LocalDateTime waktuTransaksi, String namaKasir,
                                     StatusKirim statusKirim, boolean lunas,
                                     Pembayaran pembayaran, List<DetailTransaksi> detail,
                                     double subtotal, double diskon, double totalAkhir) {
        Transaksi t = new Transaksi(idTransaksi, idempotencyKey, waktuTransaksi, namaKasir, statusKirim);
        if (detail != null) {
            t.daftarDetail.addAll(detail);
        }
        t.subtotal = subtotal;
        t.diskon = diskon;
        t.totalAkhir = totalAkhir;
        t.lunas = lunas;
        t.pembayaran = pembayaran;
        return t;
    }

    public synchronized void tambahBarang(Barang barang, int jumlah) {
        if (lunas) {
            throw new IllegalStateException("Transaksi yang sudah lunas tidak boleh diubah");
        }
        if (barang == null) {
            throw new IllegalArgumentException("Barang tidak boleh kosong");
        }
        if (jumlah <= 0) {
            throw new IllegalArgumentException("Jumlah harus lebih dari 0");
        }

        for (DetailTransaksi d : daftarDetail) {
            if (d.getBarang().getKodeBarang().equals(barang.getKodeBarang())) {
                int totalPermintaan = d.getJumlah() + jumlah;
                if (barang.getStok() < totalPermintaan) {
                    throw new IllegalStateException("Jumlah melebihi stok yang tersedia untuk "
                        + barang.getNamaBarang() + " (sisa " + barang.getStok() + ")");
                }
                d.setJumlah(totalPermintaan);
                hitungTotal();
                return;
            }
        }

        if (barang.getStok() < jumlah) {
            throw new IllegalStateException("Jumlah melebihi stok yang tersedia untuk "
                + barang.getNamaBarang() + " (sisa " + barang.getStok() + ")");
        }
        daftarDetail.add(new DetailTransaksi(barang, jumlah));
        hitungTotal();
    }

    public synchronized void ubahJumlahBarang(String kodeBarang, int jumlahBaru) {
        if (lunas) {
            throw new IllegalStateException("Transaksi yang sudah lunas tidak boleh diubah");
        }
        if (jumlahBaru <= 0) {
            hapusBarang(kodeBarang);
            return;
        }

        for (DetailTransaksi d : daftarDetail) {
            if (d.getBarang().getKodeBarang().equals(kodeBarang)) {
                if (d.getBarang().getStok() < jumlahBaru) {
                    throw new IllegalStateException("Jumlah melebihi stok yang tersedia untuk "
                        + d.getBarang().getNamaBarang() + " (sisa " + d.getBarang().getStok() + ")");
                }
                d.setJumlah(jumlahBaru);
                hitungTotal();
                return;
            }
        }
    }

    public synchronized void hapusBarang(String kodeBarang) {
        if (lunas) {
            throw new IllegalStateException("Transaksi yang sudah lunas tidak boleh diubah");
        }
        daftarDetail.removeIf(d -> d.getBarang().getKodeBarang().equals(kodeBarang));
        hitungTotal();
    }

    public void hitungTotal() {
        this.subtotal = 0.0;
        for (DetailTransaksi d : daftarDetail) {
            this.subtotal += d.getSubtotal();
        }

        if (this.subtotal > 100000.0) {
            this.diskon = this.subtotal * 0.05;
        } else {
            this.diskon = 0.0;
        }

        this.totalAkhir = this.subtotal - this.diskon;
    }

    public synchronized void selesaikanTransaksi(Pembayaran pembayaran) {
        if (lunas) {
            throw new IllegalStateException("Transaksi sudah lunas");
        }
        if (daftarDetail.isEmpty()) {
            throw new IllegalStateException("Keranjang masih kosong");
        }
        if (pembayaran == null) {
            throw new IllegalArgumentException("Pembayaran tidak boleh kosong");
        }

        hitungTotal();

        if (!pembayaran.validasi()) {
            throw new IllegalStateException("Nominal pembayaran tidak mencukupi");
        }

        for (DetailTransaksi d : daftarDetail) {
            if (d.getBarang().getStok() < d.getJumlah()) {
                throw new IllegalStateException("Stok " + d.getBarang().getNamaBarang() + " tidak mencukupi");
            }
        }

        for (DetailTransaksi d : daftarDetail) {
            boolean berhasil = d.getBarang().kurangiStok(d.getJumlah());
            if (!berhasil) {
                throw new IllegalStateException("Gagal mengurangi stok " + d.getBarang().getNamaBarang());
            }
        }

        this.pembayaran = pembayaran;
        this.lunas = true;
    }

    /**
     * Menandai transaksi sebagai "diduga duplikat". Transaksi yang sudah lunas
     * tetap tidak diubah nominalnya dan tidak dihapus; hanya alasan serta jejak
     * perubahan yang dicatat.
     */
    public synchronized void tandaiDidugaDuplikat(String alasan, String oleh) {
        if (alasan == null || alasan.trim().isEmpty()) {
            throw new IllegalArgumentException("Alasan penandaan duplikat wajib diisi");
        }
        String pencatat = oleh == null || oleh.trim().isEmpty() ? "Kasir" : oleh.trim();
        String waktu = LocalDateTime.now()
            .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));
        this.didugaDuplikat = true;
        if (this.alasanDuplikat.isEmpty()) {
            this.alasanDuplikat = alasan.trim();
        }
        String baris = waktu + " | " + pencatat + " | " + alasan.trim();
        this.jejakDuplikat = this.jejakDuplikat.isEmpty() ? baris
            : this.jejakDuplikat + "\n" + baris;
    }

    /** Dipakai saat memuat data dari database agar jejak audit tidak hilang. */
    public void pulihkanTandaDuplikat(boolean didugaDuplikat, String alasanDuplikat,
                                      String jejakDuplikat) {
        this.didugaDuplikat = didugaDuplikat;
        this.alasanDuplikat = alasanDuplikat != null ? alasanDuplikat : "";
        this.jejakDuplikat = jejakDuplikat != null ? jejakDuplikat : "";
    }

    public boolean isDidugaDuplikat() { return didugaDuplikat; }
    public String getAlasanDuplikat() { return alasanDuplikat; }
    public String getJejakDuplikat() { return jejakDuplikat; }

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
