package com.sinarmart.pos.service;

import com.sinarmart.pos.model.Barang;
import com.sinarmart.pos.model.DetailTransaksi;
import com.sinarmart.pos.model.Pembayaran;
import com.sinarmart.pos.model.PembayaranNonTunai;
import com.sinarmart.pos.model.PembayaranTunai;
import com.sinarmart.pos.model.Shift;
import com.sinarmart.pos.model.Transaksi;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Persistensi data lokal berbasis berkas JSON tanpa ketergantungan library eksternal.
 * Menangani pemuatan dan penyimpanan data Barang, Transaksi Lokal, dan Shift Kasir.
 */
public class PenyimpananLokal {
    private static final DateTimeFormatter ISO_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    public static List<Barang> muatBarang(File file) {
        List<Barang> list = new ArrayList<>();
        if (!file.exists()) {
            return list;
        }

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line.trim());
            }
            String content = sb.toString();

            // Sederhana: parse object JSON [ {...}, {...} ]
            if (content.startsWith("[") && content.endsWith("]")) {
                content = content.substring(1, content.length() - 1).trim();
                String[] objects = content.split("},\\s*\\{");
                for (String raw : objects) {
                    String clean = raw.replace("{", "").replace("}", "").trim();
                    String kode = cariNilaiString(clean, "kodeBarang");
                    String nama = cariNilaiString(clean, "namaBarang");
                    String kategori = cariNilaiString(clean, "kategori");
                    String satuan = cariNilaiString(clean, "satuan");
                    double hb = cariNilaiDouble(clean, "hargaBeli");
                    double hj = cariNilaiDouble(clean, "hargaJual");
                    int stok = cariNilaiInt(clean, "stok");
                    int stokMin = cariNilaiInt(clean, "stokMinimum");

                    if (kode != null && nama != null) {
                        list.add(new Barang(kode, nama, kategori, satuan, hb, hj, stok, stokMin));
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Gagal memuat barang.json: " + e.getMessage());
        }
        return list;
    }

    public static void simpanBarang(File file, List<Barang> daftarBarang) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("[\n");
        for (int i = 0; i < daftarBarang.size(); i++) {
            Barang b = daftarBarang.get(i);
            sb.append("  {\n");
            sb.append(String.format("    \"kodeBarang\": \"%s\",\n", escape(b.getKodeBarang())));
            sb.append(String.format("    \"namaBarang\": \"%s\",\n", escape(b.getNamaBarang())));
            sb.append(String.format("    \"kategori\": \"%s\",\n", escape(b.getKategori())));
            sb.append(String.format("    \"satuan\": \"%s\",\n", escape(b.getSatuan())));
            sb.append(String.format("    \"hargaBeli\": %.1f,\n", b.getHargaBeli()));
            sb.append(String.format("    \"hargaJual\": %.1f,\n", b.getHargaJual()));
            sb.append(String.format("    \"stok\": %d,\n", b.getStok()));
            sb.append(String.format("    \"stokMinimum\": %d\n", b.getStokMinimum()));
            sb.append("  }");
            if (i < daftarBarang.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("]\n");

        try (FileWriter writer = new FileWriter(file)) {
            writer.write(sb.toString());
        }
    }

    public static void simpanTransaksiLokal(File file, List<Transaksi> daftarTransaksi) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("[\n");
        for (int i = 0; i < daftarTransaksi.size(); i++) {
            Transaksi t = daftarTransaksi.get(i);
            sb.append("  {\n");
            sb.append(String.format("    \"idTransaksi\": \"%s\",\n", escape(t.getIdTransaksi())));
            sb.append(String.format("    \"idempotencyKey\": \"%s\",\n", escape(t.getIdempotencyKey())));
            sb.append(String.format("    \"waktuTransaksi\": \"%s\",\n", t.getWaktuTransaksi().format(ISO_FORMATTER)));
            sb.append(String.format("    \"namaKasir\": \"%s\",\n", escape(t.getNamaKasir())));
            sb.append(String.format("    \"subtotal\": %.1f,\n", t.getSubtotal()));
            sb.append(String.format("    \"diskon\": %.1f,\n", t.getDiskon()));
            sb.append(String.format("    \"totalAkhir\": %.1f,\n", t.getTotalAkhir()));
            sb.append(String.format("    \"lunas\": %b,\n", t.isLunas()));
            sb.append(String.format("    \"statusKirim\": \"%s\",\n", t.getStatusKirim().name()));
            
            // Detail items
            sb.append("    \"items\": [\n");
            List<DetailTransaksi> details = t.getDaftarDetail();
            for (int j = 0; j < details.size(); j++) {
                DetailTransaksi dt = details.get(j);
                sb.append("      { ");
                sb.append(String.format("\"kodeBarang\": \"%s\", ", escape(dt.getBarang().getKodeBarang())));
                sb.append(String.format("\"namaBarang\": \"%s\", ", escape(dt.getBarang().getNamaBarang())));
                sb.append(String.format("\"jumlah\": %d, ", dt.getJumlah()));
                sb.append(String.format("\"hargaSatuan\": %.1f, ", dt.getHargaSatuan()));
                sb.append(String.format("\"subtotal\": %.1f", dt.getSubtotal()));
                sb.append(" }");
                if (j < details.size() - 1) sb.append(",");
                sb.append("\n");
            }
            sb.append("    ]\n");
            sb.append("  }");
            if (i < daftarTransaksi.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("]\n");

        try (FileWriter writer = new FileWriter(file)) {
            writer.write(sb.toString());
        }
    }

    public static void simpanShift(File file, List<Shift> daftarShift) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("[\n");
        for (int i = 0; i < daftarShift.size(); i++) {
            Shift s = daftarShift.get(i);
            sb.append("  {\n");
            sb.append(String.format("    \"idShift\": \"%s\",\n", escape(s.getIdShift())));
            sb.append(String.format("    \"namaKasir\": \"%s\",\n", escape(s.getNamaKasir())));
            sb.append(String.format("    \"waktuBuka\": \"%s\",\n", s.getWaktuBuka().format(ISO_FORMATTER)));
            sb.append(String.format("    \"waktuTutup\": \"%s\",\n", s.getWaktuTutup() != null ? s.getWaktuTutup().format(ISO_FORMATTER) : ""));
            sb.append(String.format("    \"modalAwal\": %.1f,\n", s.getModalAwal()));
            sb.append(String.format("    \"totalPenjualanTunai\": %.1f,\n", s.getTotalPenjualanTunai()));
            sb.append(String.format("    \"totalPenjualanNonTunai\": %.1f,\n", s.getTotalPenjualanNonTunai()));
            sb.append(String.format("    \"uangFisikLaci\": %.1f,\n", s.getUangFisikLaci()));
            sb.append(String.format("    \"selisih\": %.1f,\n", s.getSelisih()));
            sb.append(String.format("    \"aktif\": %b\n", s.isAktif()));
            sb.append("  }");
            if (i < daftarShift.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("]\n");

        try (FileWriter writer = new FileWriter(file)) {
            writer.write(sb.toString());
        }
    }

    private static String escape(String s) {
        if (s == null) return "";
        return s.replace("\"", "\\\"");
    }

    private static String cariNilaiString(String raw, String key) {
        String target = "\"" + key + "\":";
        int idx = raw.indexOf(target);
        if (idx == -1) return null;
        int start = raw.indexOf("\"", idx + target.length());
        if (start == -1) return null;
        int end = raw.indexOf("\"", start + 1);
        if (end == -1) return null;
        return raw.substring(start + 1, end);
    }

    private static double cariNilaiDouble(String raw, String key) {
        String target = "\"" + key + "\":";
        int idx = raw.indexOf(target);
        if (idx == -1) return 0.0;
        int start = idx + target.length();
        int comma = raw.indexOf(",", start);
        int brace = raw.indexOf("}", start);
        int end = (comma != -1 && comma < brace) ? comma : (brace != -1 ? brace : raw.length());
        try {
            return Double.parseDouble(raw.substring(start, end).trim());
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    private static int cariNilaiInt(String raw, String key) {
        return (int) cariNilaiDouble(raw, key);
    }
}
