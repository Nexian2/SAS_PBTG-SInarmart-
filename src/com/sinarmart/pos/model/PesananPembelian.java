package com.sinarmart.pos.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Pesanan pembelian (purchase order) ke pemasok, termasuk penerimaan barang
 * dan status pembayaran tunai/utang.
 */
public class PesananPembelian {
    public enum Status {
        DRAFT,
        DIPESAN,
        DITERIMA,
        DIBATALKAN
    }

    private final String idPesanan;
    private final String idPemasok;
    private final String namaPemasok;
    private final LocalDateTime waktuPesanan;
    private final List<DetailPesanan> daftarDetail;

    private LocalDateTime waktuTerima;
    private Status status;
    private String metodePembayaran;
    private LocalDate jatuhTempo;
    private boolean dibayar;
    private LocalDateTime waktuBayar;

    public PesananPembelian(String idPesanan, String idPemasok, String namaPemasok) {
        this(idPesanan, idPemasok, namaPemasok, LocalDateTime.now(),
            null, Status.DRAFT, new ArrayList<>(), null, null, false, null);
    }

    private PesananPembelian(String idPesanan, String idPemasok, String namaPemasok,
                             LocalDateTime waktuPesanan, LocalDateTime waktuTerima,
                             Status status, List<DetailPesanan> detail,
                             String metodePembayaran, LocalDate jatuhTempo,
                             boolean dibayar, LocalDateTime waktuBayar) {
        this.idPesanan = idPesanan;
        this.idPemasok = idPemasok;
        this.namaPemasok = namaPemasok;
        this.waktuPesanan = waktuPesanan != null ? waktuPesanan : LocalDateTime.now();
        this.waktuTerima = waktuTerima;
        this.status = status != null ? status : Status.DRAFT;
        this.daftarDetail = detail != null ? detail : new ArrayList<>();
        this.metodePembayaran = metodePembayaran;
        this.jatuhTempo = jatuhTempo;
        this.dibayar = dibayar;
        this.waktuBayar = waktuBayar;
    }

    public static PesananPembelian pulihkan(String idPesanan, String idPemasok,
                                            String namaPemasok, LocalDateTime waktuPesanan,
                                            LocalDateTime waktuTerima, Status status,
                                            List<DetailPesanan> detail, String metodePembayaran,
                                            LocalDate jatuhTempo, boolean dibayar,
                                            LocalDateTime waktuBayar) {
        return new PesananPembelian(idPesanan, idPemasok, namaPemasok, waktuPesanan,
            waktuTerima, status, detail, metodePembayaran, jatuhTempo, dibayar, waktuBayar);
    }

    public void tambahDetail(DetailPesanan detail) {
        if (status != Status.DRAFT) {
            throw new IllegalStateException("Pesanan yang sudah dipesan tidak boleh diubah");
        }
        if (detail == null) {
            throw new IllegalArgumentException("Detail pesanan tidak boleh kosong");
        }
        for (DetailPesanan d : daftarDetail) {
            if (d.getBarang().getKodeBarang().equals(detail.getBarang().getKodeBarang())) {
                throw new IllegalArgumentException("Barang sudah ada pada pesanan");
            }
        }
        daftarDetail.add(detail);
    }

    public void pesan() {
        if (status != Status.DRAFT) {
            throw new IllegalStateException("Pesanan sudah diproses");
        }
        if (daftarDetail.isEmpty()) {
            throw new IllegalStateException("Pesanan masih kosong");
        }
        status = Status.DIPESAN;
    }

    public void terima(String metodePembayaran, LocalDate jatuhTempo) {
        if (status != Status.DIPESAN) {
            throw new IllegalStateException("Barang hanya dapat diterima pada pesanan berstatus DIPESAN");
        }
        this.status = Status.DITERIMA;
        this.waktuTerima = LocalDateTime.now();
        this.metodePembayaran = metodePembayaran;
        this.jatuhTempo = jatuhTempo;
        this.dibayar = "TUNAI".equalsIgnoreCase(metodePembayaran);
        if (this.dibayar) {
            this.waktuBayar = this.waktuTerima;
        }
    }

    public void bayarUtang() {
        if (status != Status.DITERIMA) {
            throw new IllegalStateException("Pesanan belum diterima");
        }
        if (!"UTANG".equalsIgnoreCase(metodePembayaran)) {
            throw new IllegalStateException("Pesanan ini bukan pembelian utang");
        }
        if (dibayar) {
            throw new IllegalStateException("Utang sudah dibayar");
        }
        dibayar = true;
        waktuBayar = LocalDateTime.now();
    }

    public void batalkan() {
        if (status == Status.DITERIMA) {
            throw new IllegalStateException("Pesanan yang sudah diterima tidak dapat dibatalkan");
        }
        if (status == Status.DIBATALKAN) {
            throw new IllegalStateException("Pesanan sudah dibatalkan");
        }
        status = Status.DIBATALKAN;
    }

    public double getTotal() {
        double total = 0;
        for (DetailPesanan d : daftarDetail) {
            total += d.getSubtotal();
        }
        return total;
    }

    public double getTotalDiterima() {
        double total = 0;
        for (DetailPesanan d : daftarDetail) {
            total += d.getSubtotalDiterima();
        }
        return total;
    }

    public int getTotalRusak() {
        int total = 0;
        for (DetailPesanan d : daftarDetail) {
            total += d.getJumlahRusak();
        }
        return total;
    }

    public boolean adaRusakMenungguVerifikasi() {
        for (DetailPesanan d : daftarDetail) {
            if (d.getJumlahRusak() > 0 && !d.isRusakDiverifikasi()) {
                return true;
            }
        }
        return false;
    }

    public boolean isTerlambat() {
        return "UTANG".equalsIgnoreCase(metodePembayaran) && !dibayar
            && jatuhTempo != null && LocalDate.now().isAfter(jatuhTempo);
    }

    public String getIdPesanan() { return idPesanan; }
    public String getIdPemasok() { return idPemasok; }
    public String getNamaPemasok() { return namaPemasok; }
    public LocalDateTime getWaktuPesanan() { return waktuPesanan; }
    public LocalDateTime getWaktuTerima() { return waktuTerima; }
    public Status getStatus() { return status; }
    public List<DetailPesanan> getDaftarDetail() { return Collections.unmodifiableList(daftarDetail); }
    public String getMetodePembayaran() { return metodePembayaran; }
    public LocalDate getJatuhTempo() { return jatuhTempo; }
    public boolean isDibayar() { return dibayar; }
    public LocalDateTime getWaktuBayar() { return waktuBayar; }
}