package com.sinarmart.pos.model;

import java.time.LocalDateTime;

/**
 * Entitas Shift Kasir Toko Sinar Mart.
 * Sesuai aturan 9: Satu kasir hanya boleh memiliki satu shift terbuka pada satu waktu.
 * Menghitung selisih uang fisik laci kasir terhadap (modal awal + penjualan tunai).
 */
public class Shift {
    private final String idShift;
    private final String namaKasir;
    private final LocalDateTime waktuBuka;
    private LocalDateTime waktuTutup;
    private final double modalAwal;
    private double totalPenjualanTunai;
    private double totalPenjualanNonTunai;
    private int jumlahTransaksi;
    private double uangFisikLaci;
    private double selisih;
    private boolean aktif;

    public Shift(String idShift, String namaKasir, double modalAwal) {
        if (modalAwal < 0) {
            throw new IllegalArgumentException("Modal awal tidak boleh negatif!");
        }
        this.idShift = idShift;
        this.namaKasir = namaKasir != null ? namaKasir : "Kasir";
        this.waktuBuka = LocalDateTime.now();
        this.modalAwal = modalAwal;
        this.totalPenjualanTunai = 0.0;
        this.totalPenjualanNonTunai = 0.0;
        this.jumlahTransaksi = 0;
        this.uangFisikLaci = 0.0;
        this.selisih = 0.0;
        this.aktif = true;
    }

    public synchronized void catatTransaksi(Transaksi transaksi) {
        if (!aktif) {
            throw new IllegalStateException("Shift sudah ditutup! Transaksi tidak dapat dicatat ke shift ini.");
        }
        if (transaksi == null || !transaksi.isLunas()) {
            throw new IllegalArgumentException("Hanya transaksi lunas yang dapat dicatat ke rekap shift!");
        }

        jumlahTransaksi++;
        if (transaksi.getPembayaran() instanceof PembayaranTunai) {
            // Yang masuk kas kasir secara fisik adalah total belanja yang harus dibayar
            totalPenjualanTunai += transaksi.getTotalAkhir();
        } else {
            totalPenjualanNonTunai += transaksi.getTotalAkhir();
        }
    }

    public double getUangSeharusnyaDiLaci() {
        return modalAwal + totalPenjualanTunai;
    }

    /**
     * Menutup shift dan mengunci statusnya.
     * Menghitung selisih = Uang Fisik - (Modal Awal + Penjualan Tunai)
     */
    public synchronized void tutupShift(double uangFisikLaci) {
        if (!aktif) {
            throw new IllegalStateException("Shift ini sudah dalam keadaan ditutup!");
        }
        this.uangFisikLaci = uangFisikLaci;
        this.selisih = uangFisikLaci - getUangSeharusnyaDiLaci();
        this.waktuTutup = LocalDateTime.now();
        this.aktif = false;
    }

    // Getters
    public String getIdShift() { return idShift; }
    public String getNamaKasir() { return namaKasir; }
    public LocalDateTime getWaktuBuka() { return waktuBuka; }
    public LocalDateTime getWaktuTutup() { return waktuTutup; }
    public double getModalAwal() { return modalAwal; }
    public double getTotalPenjualanTunai() { return totalPenjualanTunai; }
    public double getTotalPenjualanNonTunai() { return totalPenjualanNonTunai; }
    public int getJumlahTransaksi() { return jumlahTransaksi; }
    public double getUangFisikLaci() { return uangFisikLaci; }
    public double getSelisih() { return selisih; }
    public boolean isAktif() { return aktif; }
}
