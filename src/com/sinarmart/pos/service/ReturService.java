package com.sinarmart.pos.service;

import com.sinarmart.pos.model.Barang;
import com.sinarmart.pos.model.DetailRetur;
import com.sinarmart.pos.model.DetailTransaksi;
import com.sinarmart.pos.model.Retur;
import com.sinarmart.pos.model.Transaksi;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Logika bisnis retur (P5): pengajuan maksimal 2 hari, validasi sisa barang,
 * persetujuan pemilik, pengembalian stok barang baik, dan pencatatan kerugian.
 */
public final class ReturService {
    private static final DateTimeFormatter TANGGAL_ID = DateTimeFormatter.ofPattern("yyyyMMdd");
    public static final int BATAS_HARI = 2;

    private ReturService() {
    }

    public static int sisaBolehRetur(Transaksi transaksi, String kodeBarang,
                                     List<Retur> daftarRetur) {
        if (transaksi == null) return 0;
        int dibeli = 0;
        for (DetailTransaksi d : transaksi.getDaftarDetail()) {
            if (d.getBarang().getKodeBarang().equals(kodeBarang)) {
                dibeli += d.getJumlah();
            }
        }
        return Math.max(0, dibeli - jumlahSudahDiretur(transaksi.getIdTransaksi(), kodeBarang, daftarRetur));
    }

    public static int jumlahSudahDiretur(String idTransaksi, String kodeBarang,
                                         List<Retur> daftarRetur) {
        int total = 0;
        for (Retur r : daftarRetur) {
            if (!r.getIdTransaksi().equals(idTransaksi)) continue;
            if (r.getStatus() == Retur.Status.DITOLAK) continue;
            for (DetailRetur d : r.getDaftarDetail()) {
                if (d.getBarang().getKodeBarang().equals(kodeBarang)) {
                    total += d.getJumlah();
                }
            }
        }
        return total;
    }

    public static Retur ajukan(Transaksi transaksi, List<DetailRetur> detail,
                               String namaKasir, String alasan, List<Retur> daftarRetur) {
        if (transaksi == null || !transaksi.isLunas()) {
            throw new IllegalArgumentException("Retur hanya untuk transaksi yang sudah lunas");
        }
        long umur = ChronoUnit.DAYS.between(
            transaksi.getWaktuTransaksi().toLocalDate(), LocalDate.now());
        if (umur > BATAS_HARI) {
            throw new IllegalStateException("Retur hanya dapat diajukan paling lambat "
                + BATAS_HARI + " hari setelah pembelian");
        }
        if (detail == null || detail.isEmpty()) {
            throw new IllegalArgumentException("Pilih minimal satu barang yang diretur");
        }

        Set<String> kodeUnik = new HashSet<>();
        for (DetailRetur d : detail) {
            String kode = d.getBarang().getKodeBarang();
            if (!kodeUnik.add(kode)) {
                throw new IllegalArgumentException("Barang yang sama tidak boleh dua kali");
            }
            int sisa = sisaBolehRetur(transaksi, kode, daftarRetur);
            int dibeli = 0;
            for (DetailTransaksi td : transaksi.getDaftarDetail()) {
                if (td.getBarang().getKodeBarang().equals(kode)) {
                    dibeli += td.getJumlah();
                }
            }
            if (dibeli == 0) {
                throw new IllegalArgumentException("Barang tidak ada pada transaksi ini");
            }
            if (d.getJumlah() > sisa) {
                throw new IllegalArgumentException("Jumlah retur " + d.getBarang().getNamaBarang()
                    + " melebihi sisa yang dapat diretur (" + sisa + ")");
            }
        }

        Retur retur = new Retur(idBerikutnya(daftarRetur), transaksi.getIdTransaksi(),
            namaKasir, alasan, detail);
        daftarRetur.add(retur);
        DatabaseLokal.simpanRetur(daftarRetur);
        return retur;
    }

    public static void setujui(Retur retur, List<Barang> daftarBarang, List<Retur> daftarRetur) {
        if (retur == null) {
            throw new IllegalArgumentException("Pilih retur terlebih dahulu");
        }
        if (retur.getStatus() != Retur.Status.DIAJUKAN) {
            throw new IllegalStateException("Retur sudah diproses");
        }
        for (DetailRetur d : retur.getDaftarDetail()) {
            if (d.getKondisi() == DetailRetur.Kondisi.BAIK) {
                d.getBarang().tambahStok(d.getJumlah());
            }
        }
        retur.setujui();
        DatabaseLokal.simpanBarang(daftarBarang);
        DatabaseLokal.simpanRetur(daftarRetur);
    }

    public static void tolak(Retur retur, List<Retur> daftarRetur) {
        if (retur == null) {
            throw new IllegalArgumentException("Pilih retur terlebih dahulu");
        }
        retur.tolak();
        DatabaseLokal.simpanRetur(daftarRetur);
    }

    private static String idBerikutnya(List<Retur> daftarRetur) {
        String prefix = "RTR-" + LocalDate.now().format(TANGGAL_ID) + "-";
        int nomor = 1;
        for (Retur r : daftarRetur) {
            String id = r.getIdRetur();
            if (id != null && id.startsWith(prefix)) {
                try {
                    nomor = Math.max(nomor, Integer.parseInt(id.substring(prefix.length())) + 1);
                } catch (NumberFormatException ignored) {}
            }
        }
        return prefix + String.format("%03d", nomor);
    }
}