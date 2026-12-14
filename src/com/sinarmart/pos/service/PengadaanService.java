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
 * Logika bisnis pengadaan (P2): daftar pemasok, pesanan pembelian,
 * penerimaan barang baik/rusak, verifikasi pemilik, dan utang dagang.
 */
public final class PengadaanService {
    private static final DateTimeFormatter TANGGAL_ID = DateTimeFormatter.ofPattern("yyyyMMdd");

    private static final String[][] PEMASOK_AWAL = {
        {"PMK-001", "CV Sumber Rezeki", "021-5550101", "Jl. Grosir No. 1"},
        {"PMK-002", "PT Duta Sembako", "021-5550102", "Jl. Pasar Baru No. 8"},
        {"PMK-003", "UD Makmur Jaya", "021-5550103", "Jl. Raya Industri No. 12"},
        {"PMK-004", "CV Air Segar Nusantara", "021-5550104", "Jl. Tirta No. 3"},
        {"PMK-005", "PT Minyak Sejahtera", "021-5550105", "Jl. Cempaka No. 21"},
        {"PMK-006", "UD Teh Nusantara", "021-5550106", "Jl. Riau No. 17"},
        {"PMK-007", "CV Sabun Bersih", "021-5550107", "Jl. Melati No. 5"},
        {"PMK-008", "PT Gula Manis", "021-5550108", "Jl. Tebu No. 9"},
        {"PMK-009", "UD Biskuit Rasa", "021-5550109", "Jl. Kenanga No. 14"},
        {"PMK-010", "CV Susu Segar", "021-5550110", "Jl. Anggrek No. 2"},
        {"PMK-011", "PT Beras Utama", "021-5550111", "Jl. Sawah No. 31"},
        {"PMK-012", "UD Plastik Jaya", "021-5550112", "Jl. Karya No. 6"}
    };

    private PengadaanService() {
    }

    public static void siapkanPemasokBawaan(List<Pemasok> daftarPemasok) {
        Set<String> idAda = new HashSet<>();
        for (Pemasok p : daftarPemasok) {
            idAda.add(p.getIdPemasok());
        }
        boolean berubah = false;
        for (String[] data : PEMASOK_AWAL) {
            if (!idAda.contains(data[0])) {
                daftarPemasok.add(new Pemasok(data[0], data[1], data[2], data[3]));
                berubah = true;
            }
        }
        if (berubah) {
            daftarPemasok.sort((a, b) -> a.getIdPemasok().compareTo(b.getIdPemasok()));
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
        return buatPesananStokMenipis(daftarBarang, daftarPesanan, pemasok, Map.of());
    }

    /**
     * Sama seperti versi otomatis, tetapi kuantitas tiap barang dapat
     * ditentukan pengguna melalui {@code jumlahPesan}.
     */
    public static PesananPembelian buatPesananStokMenipis(List<Barang> daftarBarang,
                                                          List<PesananPembelian> daftarPesanan,
                                                          Pemasok pemasok,
                                                          Map<String, Integer> jumlahPesan) {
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
            if (jumlahPesan != null && jumlahPesan.containsKey(b.getKodeBarang())) {
                saran = jumlahPesan.get(b.getKodeBarang());
            }
            if (saran <= 0) {
                throw new IllegalArgumentException("Kuantitas pesan " + b.getNamaBarang()
                    + " harus lebih dari 0");
            }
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
        terima(pesanan, daftarBarang, daftarPesanan, jumlahDiterima, Map.of(),
            metodePembayaran, jatuhTempo);
    }

    /**
     * Mencatat penerimaan fisik. Barang dengan kondisi baik menambah stok jual,
     * sedangkan barang rusak ditahan sebagai "Menunggu Verifikasi Pemilik".
     */
    public static void terima(PesananPembelian pesanan, List<Barang> daftarBarang,
                              List<PesananPembelian> daftarPesanan,
                              Map<String, Integer> jumlahDiterima,
                              Map<String, Integer> jumlahRusak,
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
            String kode = d.getBarang().getKodeBarang();
            int qty = jumlahDiterima.getOrDefault(kode, d.getJumlah());
            int rusak = jumlahRusak.getOrDefault(kode, 0);
            if (qty < 0 || qty > d.getJumlah()) {
                throw new IllegalArgumentException("Jumlah diterima " + d.getBarang().getNamaBarang()
                    + " harus antara 0 dan " + d.getJumlah());
            }
            if (rusak < 0 || rusak > qty) {
                throw new IllegalArgumentException("Jumlah rusak " + d.getBarang().getNamaBarang()
                    + " tidak boleh melebihi jumlah diterima");
            }
            totalDiterima += qty;
        }
        if (totalDiterima == 0) {
            throw new IllegalArgumentException("Minimal satu barang harus diterima");
        }

        for (DetailPesanan d : pesanan.getDaftarDetail()) {
            String kode = d.getBarang().getKodeBarang();
            int qty = jumlahDiterima.getOrDefault(kode, d.getJumlah());
            int rusak = Math.min(jumlahRusak.getOrDefault(kode, 0), qty);
            int baik = qty - rusak;
            d.setJumlahDiterima(qty);
            d.setJumlahRusak(rusak);
            if (baik > 0) {
                d.getBarang().tambahStok(baik);
            }
        }
        pesanan.terima(metodePembayaran, jatuhTempo);

        DatabaseLokal.simpanBarang(daftarBarang);
        DatabaseLokal.simpanPesanan(daftarPesanan);
    }

    /**
     * Verifikasi pemilik atas barang rusak. Barang tidak ditambahkan ke stok
     * jual, tetapi statusnya berubah menjadi retur pemasok.
     */
    public static void verifikasiBarangRusak(PesananPembelian pesanan,
                                             List<PesananPembelian> daftarPesanan,
                                             List<Barang> daftarBarang) {
        if (pesanan == null) {
            throw new IllegalArgumentException("Pilih pesanan terlebih dahulu");
        }
        boolean ada = false;
        for (DetailPesanan d : pesanan.getDaftarDetail()) {
            if (d.getJumlahRusak() > 0 && !d.isRusakDiverifikasi()) {
                d.verifikasiRusak();
                ada = true;
            }
        }
        if (!ada) {
            throw new IllegalStateException("Tidak ada barang rusak yang menunggu verifikasi");
        }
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