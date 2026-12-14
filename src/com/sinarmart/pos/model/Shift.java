package com.sinarmart.pos.model;

import java.time.LocalDateTime;
import java.util.List;

public class Shift {
    private final String idShift;
    private final String namaKasir;
    private int nomorShift;
    private LocalDateTime waktuBuka;
    private LocalDateTime waktuTutup;
    private final double modalAwal;
    private double totalPenjualanTunai;
    private double totalPenjualanNonTunai;
    private int jumlahTransaksi;
    private double uangFisikLaci;
    private double selisih;
    private double pengeluaranKas;
    private boolean aktif;
    private String catatanTutup = "";
    private boolean perluKlarifikasi;

    public Shift(String idShift, String namaKasir, double modalAwal) {
        if (modalAwal < 0) {
            throw new IllegalArgumentException("Modal awal tidak boleh negatif");
        }
        this.idShift = idShift;
        this.namaKasir = namaKasir != null ? namaKasir : "Kasir";
        this.nomorShift = 1;
        this.waktuBuka = LocalDateTime.now();
        this.modalAwal = modalAwal;
        this.totalPenjualanTunai = 0.0;
        this.totalPenjualanNonTunai = 0.0;
        this.jumlahTransaksi = 0;
        this.uangFisikLaci = 0.0;
        this.selisih = 0.0;
        this.pengeluaranKas = 0.0;
        this.aktif = true;
    }


    public static Shift pulihkan(String idShift, String namaKasir, LocalDateTime waktuBuka,
                                 LocalDateTime waktuTutup, double modalAwal,
                                 double totalPenjualanTunai, double totalPenjualanNonTunai,
                                 double uangFisikLaci, double selisih, boolean aktif) {
        Shift s = new Shift(idShift, namaKasir, modalAwal);
        if (waktuBuka != null) {
            s.waktuBuka = waktuBuka;
        }
        s.waktuTutup = waktuTutup;
        s.totalPenjualanTunai = totalPenjualanTunai;
        s.totalPenjualanNonTunai = totalPenjualanNonTunai;
        s.uangFisikLaci = uangFisikLaci;
        s.selisih = selisih;
        s.aktif = aktif;
        return s;
    }

    public static Shift pulihkan(String idShift, String namaKasir, int nomorShift,
                                 LocalDateTime waktuBuka, LocalDateTime waktuTutup,
                                 double modalAwal, double totalPenjualanTunai,
                                 double totalPenjualanNonTunai, double uangFisikLaci,
                                 double selisih, boolean aktif) {
        Shift s = pulihkan(idShift, namaKasir, waktuBuka, waktuTutup, modalAwal,
            totalPenjualanTunai, totalPenjualanNonTunai, uangFisikLaci, selisih, aktif);
        s.nomorShift = nomorShift > 0 ? nomorShift : 1;
        return s;
    }

    public static Shift pulihkan(String idShift, String namaKasir, int nomorShift,
                                 LocalDateTime waktuBuka, LocalDateTime waktuTutup,
                                 double modalAwal, double totalPenjualanTunai,
                                 double totalPenjualanNonTunai, double uangFisikLaci,
                                 double selisih, double pengeluaranKas, boolean aktif) {
        Shift s = pulihkan(idShift, namaKasir, nomorShift, waktuBuka, waktuTutup, modalAwal,
            totalPenjualanTunai, totalPenjualanNonTunai, uangFisikLaci, selisih, aktif);
        s.pengeluaranKas = Math.max(0, pengeluaranKas);
        return s;
    }

    public static Shift pulihkan(String idShift, String namaKasir, int nomorShift,
                                 LocalDateTime waktuBuka, LocalDateTime waktuTutup,
                                 double modalAwal, double totalPenjualanTunai,
                                 double totalPenjualanNonTunai, double uangFisikLaci,
                                 double selisih, double pengeluaranKas,
                                 String catatanTutup, boolean perluKlarifikasi,
                                 boolean aktif) {
        Shift s = pulihkan(idShift, namaKasir, nomorShift, waktuBuka, waktuTutup,
            modalAwal, totalPenjualanTunai, totalPenjualanNonTunai, uangFisikLaci,
            selisih, pengeluaranKas, aktif);
        s.catatanTutup = catatanTutup != null ? catatanTutup : "";
        s.perluKlarifikasi = perluKlarifikasi;
        return s;
    }


    public static void validasiBukaShift(List<Shift> daftarShift, String namaKasir) {
        if (daftarShift == null || namaKasir == null) return;
        for (Shift s : daftarShift) {
            if (s.isAktif() && s.getNamaKasir().equalsIgnoreCase(namaKasir.trim())) {
                throw new IllegalStateException(
                    "Kasir \"" + namaKasir.trim() + "\" sudah memiliki shift aktif ("
                    + s.getIdShift() + "). Tutup shift terlebih dahulu.");
            }
        }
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
        return modalAwal + totalPenjualanTunai - pengeluaranKas;
    }

    /**
     * Mencatat pengeluaran kas dari laci (mis. beli kantong plastik) yang
     * telah diizinkan pemilik. Nilai ini mengurangi uang yang seharusnya ada.
     */
    public synchronized void catatPengeluaranKas(double nominal) {
        if (!aktif) {
            throw new IllegalStateException("Shift sudah ditutup");
        }
        if (nominal < 0) {
            throw new IllegalArgumentException("Pengeluaran kas tidak boleh negatif");
        }
        if (nominal > modalAwal + totalPenjualanTunai - pengeluaranKas) {
            throw new IllegalStateException("Pengeluaran melebihi uang tunai di laci");
        }
        this.pengeluaranKas += nominal;
    }

    /**
     * Mencatat catatan tutup shift, mis. "ambil Rp5.000". Catatan yang
     * menyebut pengambilan uang tanpa rincian ditandai perlu klarifikasi.
     */
    public synchronized void catatCatatanTutup(String catatan, boolean perluKlarifikasi) {
        this.catatanTutup = catatan != null ? catatan.trim() : "";
        this.perluKlarifikasi = perluKlarifikasi && !this.catatanTutup.isEmpty();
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
    public int getNomorShift() { return nomorShift; }
    public void setNomorShift(int nomorShift) {
        if (nomorShift < 1) {
            throw new IllegalArgumentException("Nomor shift minimal 1");
        }
        this.nomorShift = nomorShift;
    }
    public LocalDateTime getWaktuBuka() { return waktuBuka; }
    public LocalDateTime getWaktuTutup() { return waktuTutup; }
    public double getModalAwal() { return modalAwal; }
    public double getTotalPenjualanTunai() { return totalPenjualanTunai; }
    public double getTotalPenjualanNonTunai() { return totalPenjualanNonTunai; }
    public int getJumlahTransaksi() { return jumlahTransaksi; }
    public double getUangFisikLaci() { return uangFisikLaci; }
    public double getSelisih() { return selisih; }
    public double getPengeluaranKas() { return pengeluaranKas; }
    public String getCatatanTutup() { return catatanTutup; }
    public boolean isPerluKlarifikasi() { return perluKlarifikasi; }
    public boolean isAktif() { return aktif; }
}
