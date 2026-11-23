package com.sinarmart.pos.model;

import java.time.LocalDateTime;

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
            throw new IllegalArgumentException("Modal awal tidak boleh negatif");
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
            throw new IllegalStateException("Shift sudah ditutup");
        }
        if (transaksi == null || !transaksi.isLunas()) {
            throw new IllegalArgumentException("Transaksi belum lunas");
        }

        jumlahTransaksi++;
        if (transaksi.getPembayaran() instanceof PembayaranTunai) {
            totalPenjualanTunai += transaksi.getTotalAkhir();
        } else {
            totalPenjualanNonTunai += transaksi.getTotalAkhir();
        }
    }

    public double getUangSeharusnyaDiLaci() {
        return modalAwal + totalPenjualanTunai;
    }

    public synchronized void tutupShift(double uangFisikLaci) {
        if (!aktif) {
            throw new IllegalStateException("Shift sudah ditutup");
        }
        this.uangFisikLaci = uangFisikLaci;
        this.selisih = uangFisikLaci - getUangSeharusnyaDiLaci();
        this.waktuTutup = LocalDateTime.now();
        this.aktif = false;
    }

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
