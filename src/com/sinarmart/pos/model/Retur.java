package com.sinarmart.pos.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;


public class Retur {
    public enum Status {
        DIAJUKAN,
        DISETUJUI,
        DITOLAK
    }

    private final String idRetur;
    private final String idTransaksi;
    private final LocalDateTime waktu;
    private final String namaKasir;
    private final List<DetailRetur> daftarDetail;
    private final String alasan;
    private Status status;

    public Retur(String idRetur, String idTransaksi, String namaKasir, String alasan,
                 List<DetailRetur> detail) {
        this(idRetur, idTransaksi, LocalDateTime.now(), namaKasir, alasan,
            Status.DIAJUKAN, detail);
    }

    private Retur(String idRetur, String idTransaksi, LocalDateTime waktu, String namaKasir,
                  String alasan, Status status, List<DetailRetur> detail) {
        this.idRetur = idRetur;
        this.idTransaksi = idTransaksi;
        this.waktu = waktu != null ? waktu : LocalDateTime.now();
        this.namaKasir = namaKasir != null ? namaKasir : "Kasir";
        this.alasan = alasan;
        this.status = status != null ? status : Status.DIAJUKAN;
        this.daftarDetail = detail != null ? detail : new ArrayList<>();
    }

    public static Retur pulihkan(String idRetur, String idTransaksi, LocalDateTime waktu,
                                 String namaKasir, String alasan, Status status,
                                 List<DetailRetur> detail) {
        return new Retur(idRetur, idTransaksi, waktu, namaKasir, alasan, status, detail);
    }

    public void setujui() {
        if (status != Status.DIAJUKAN) {
            throw new IllegalStateException("Retur sudah diproses");
        }
        status = Status.DISETUJUI;
    }

    public void tolak() {
        if (status != Status.DIAJUKAN) {
            throw new IllegalStateException("Retur sudah diproses");
        }
        status = Status.DITOLAK;
    }

    public double getTotalKembali() {
        double total = 0;
        for (DetailRetur d : daftarDetail) {
            total += d.getSubtotal();
        }
        return total;
    }

    public double getKerugian() {
        double total = 0;
        for (DetailRetur d : daftarDetail) {
            total += d.getKerugian();
        }
        return total;
    }

    public String getIdRetur() { return idRetur; }
    public String getIdTransaksi() { return idTransaksi; }
    public LocalDateTime getWaktu() { return waktu; }
    public String getNamaKasir() { return namaKasir; }
    public String getAlasan() { return alasan; }
    public Status getStatus() { return status; }
    public List<DetailRetur> getDaftarDetail() { return Collections.unmodifiableList(daftarDetail); }
}