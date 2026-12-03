package com.sinarmart.pos.service;

import com.sinarmart.pos.model.Barang;
import com.sinarmart.pos.model.DetailPesanan;
import com.sinarmart.pos.model.Pemasok;
import com.sinarmart.pos.model.PesananPembelian;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Logika bisnis pengadaan (P2): membuat pesanan dari daftar stok menipis,
 * menerima barang, dan membayar utang. GUI hanya memanggil method di sini.
 */
public final class PengadaanService {
    private static final DateTimeFormatter TANGGAL_ID = DateTimeFormatter.ofPattern("yyyyMMdd");

    private PengadaanService() {
    }

    public static void siapkanPemasokBawaan(List<Pemasok> daftarPemasok) {
        if (daftarPemasok.isEmpty()) {
            Pemasok pemasok = new Pemasok("PMK-001", "Pemasok Utama",
                "021-000000", "Alamat pemasok contoh");
            daftarPemasok.add(pemasok);
            DatabaseLokal.simpanPemasok(daftarPemasok);
        }
    }

    /**
     * Membuat pesanan langsung berstatus DIPESAN untuk semua barang yang
     * stoknya di bawah batas minimum dan belum ada pada pesanan terbuka.
     */
    public static PesananPembelian buatPesananStokMenipis(List<Barang> daftarBarang,
                                                          List<PesananPembelian> daftarPesanan,
                                                          Pemasok pemasok) {
        if (pemasok == null) {
            throw new IllegalArgumentException("Pilih pemasok terlebih dahulu");
        }
        if (!pemasok.isAktif()) {
            throw new IllegalArgumentException("Pemasok tidak aktif");
        }

        Set<String> sudahDipesan = new HashSet<>();
        for (PesananPembelian p : daftarPesanan) {
            if (p.getStatus() == PesananPembelian.Status.DRAFT
                || p.getStatus() == PesananPembelian.Status.DIPESAN) {
                for (DetailPesanan d : p.getDaftarDetail()) {
                    sudahDipesan.add(d.getBarang().getKodeBarang());
                }
            }
        }

        String id = idPesananBerikutnya(daftarPesanan);
        PesananPembelian pesanan = new PesananPembelian(id, pemasok.getIdPemasok(),
            pemasok.getNama());

        for (Barang b : daftarBarang) {
            if (!b.isAktif() || !b.isStokMenipis() || sudahDipesan.contains(b.getKodeBarang())) {
                continue;
            }
            int saran = Math.max(1, b.getStokMinimum() - b.getStok());
            pesanan.tambahDetail(new DetailPesanan(b, saran, b.getHargaBeli()));
        }

        if (pesanan.getDaftarDetail().isEmpty()) {
            throw new IllegalStateException(
                "Tidak ada barang stok menipis yang belum dipesan");
        }
        pesanan.pesan();
        daftarPesanan.add(pesanan);
        DatabaseLokal.simpanPesanan(daftarPesanan);
        return pesanan;
    }

    public static void pesan(PesananPembelian pesanan, List<PesananPembelian> daftarPesanan) {
        pesanan.pesan();
        DatabaseLokal.simpanPesanan(daftarPesanan);
    }

    public static void terima(PesananPembelian pesanan, List<Barang> daftarBarang,
                              List<PesananPembelian> daftarPesanan,
                              Map<String, Integer> jumlahDiterima,
                              String metodePembayaran, LocalDate jatuhTempo) {
        if (pesanan == null) {
            throw new IllegalArgumentException("Pilih pesanan terlebih dahulu");
        }
        if (metodePembayaran == null
            || (!"TUNAI".equalsIgnoreCase(metodePembayaran)
                && !"UTANG".equalsIgnoreCase(metodePembayaran))) {
            throw new IllegalArgumentException("Metode pembayaran harus TUNAI atau UTANG");
        }
        if ("UTANG".equalsIgnoreCase(metodePembayaran) && jatuhTempo == null) {
            throw new IllegalArgumentException("Tanggal jatuh tempo wajib diisi untuk utang");
        }

        int totalDiterima = 0;
        for (DetailPesanan d : pesanan.getDaftarDetail()) {
            int qty = jumlahDiterima.getOrDefault(d.getBarang().getKodeBarang(), d.getJumlah());
            if (qty < 0 || qty > d.getJumlah()) {
                throw new IllegalArgumentException("Jumlah diterima " + d.getBarang().getNamaBarang()
                    + " harus antara 0 dan " + d.getJumlah());
            }
            totalDiterima += qty;
        }
        if (totalDiterima == 0) {
            throw new IllegalArgumentException("Minimal satu barang harus diterima");
        }

        for (DetailPesanan d : pesanan.getDaftarDetail()) {
            int qty = jumlahDiterima.getOrDefault(d.getBarang().getKodeBarang(), d.getJumlah());
            d.setJumlahDiterima(qty);
            if (qty > 0) {
                d.getBarang().tambahStok(qty);
            }
        }
        pesanan.terima(metodePembayaran, jatuhTempo);

        DatabaseLokal.simpanBarang(daftarBarang);
        DatabaseLokal.simpanPesanan(daftarPesanan);
    }

    public static void bayarUtang(PesananPembelian pesanan,
                                  List<PesananPembelian> daftarPesanan) {
        if (pesanan == null) {
            throw new IllegalArgumentException("Pilih pesanan terlebih dahulu");
        }
        pesanan.bayarUtang();
        DatabaseLokal.simpanPesanan(daftarPesanan);
    }

    public static void batalkan(PesananPembelian pesanan,
                                List<PesananPembelian> daftarPesanan) {
        if (pesanan == null) {
            throw new IllegalArgumentException("Pilih pesanan terlebih dahulu");
        }
        pesanan.batalkan();
        DatabaseLokal.simpanPesanan(daftarPesanan);
    }

    private static String idPesananBerikutnya(List<PesananPembelian> daftarPesanan) {
        String prefix = "PO-" + LocalDate.now().format(TANGGAL_ID) + "-";
        int nomor = 1;
        for (PesananPembelian p : daftarPesanan) {
            String id = p.getIdPesanan();
            if (id != null && id.startsWith(prefix)) {
                try {
                    nomor = Math.max(nomor, Integer.parseInt(id.substring(prefix.length())) + 1);
                } catch (NumberFormatException ignored) {}
            }
        }
        return prefix + String.format("%03d", nomor);
    }
}