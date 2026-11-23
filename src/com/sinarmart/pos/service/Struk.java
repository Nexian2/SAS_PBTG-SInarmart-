package com.sinarmart.pos.service;

import com.sinarmart.pos.model.DetailTransaksi;
import com.sinarmart.pos.model.PembayaranTunai;
import com.sinarmart.pos.model.Transaksi;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Service untuk memformat struk belanja dan mencetaknya ke berkas .txt
 * sesuai spesifikasi visual Toko Sinar Mart.
 */
public class Struk {
    private static final String NAMA_TOKO = "        TOKO SINAR MART\n   Jl. Mawar No. 12, Kota Contoh\n";
    private static final String GARIS = "----------------------------------\n";
    private static final DateTimeFormatter TGL_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private static final DecimalFormat RUPIAH_FORMAT;
    static {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.GERMANY); // Pemisah ribuan titik
        RUPIAH_FORMAT = new DecimalFormat("#,##0", symbols);
    }

    public static String formatRupiah(double nominal) {
        return RUPIAH_FORMAT.format(nominal);
    }

    public static String generateTeksStruk(Transaksi t) {
        StringBuilder sb = new StringBuilder();
        sb.append(NAMA_TOKO);
        sb.append(GARIS);
        sb.append(String.format("No   : %s\n", t.getIdTransaksi()));
        sb.append(String.format("Tgl  : %s\n", t.getWaktuTransaksi().format(TGL_FORMATTER)));
        sb.append(String.format("Kasir: %s\n", t.getNamaKasir()));
        sb.append(GARIS);

        for (DetailTransaksi d : t.getDaftarDetail()) {
            String nama = d.getBarang().getNamaBarang();
            if (nama.length() > 14) {
                nama = nama.substring(0, 14);
            }
            String detailQty = String.format("%d x %s", d.getJumlah(), formatRupiah(d.getHargaSatuan()));
            String subtotalStr = formatRupiah(d.getSubtotal());

            // Format baris item lebar 34 karakter
            sb.append(String.format("%-14s %-10s %8s\n", nama, detailQty, subtotalStr));
        }

        sb.append(GARIS);
        sb.append(String.format("%-22s %11s\n", "Subtotal", formatRupiah(t.getSubtotal())));

        if (t.getDiskon() > 0) {
            sb.append(String.format("%-22s %11s\n", "Diskon 5%", "-" + formatRupiah(t.getDiskon())));
        }

        sb.append(String.format("%-22s %11s\n", "TOTAL", formatRupiah(t.getTotalAkhir())));

        if (t.getPembayaran() != null) {
            String labelBayar = t.getPembayaran().getMetode();
            sb.append(String.format("%-22s %11s\n", labelBayar, formatRupiah(t.getPembayaran().getJumlahBayar())));
            if (t.getPembayaran() instanceof PembayaranTunai) {
                sb.append(String.format("%-22s %11s\n", "Kembali", formatRupiah(t.getPembayaran().hitungKembalian())));
            }
        }

        sb.append(GARIS);
        sb.append("  Terima kasih, selamat belanja\n");
        return sb.toString();
    }

    public static File cetakKeFile(Transaksi t, String folderPath) throws IOException {
        File dir = new File(folderPath);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        File strukFile = new File(dir, t.getIdTransaksi() + ".txt");
        try (FileWriter writer = new FileWriter(strukFile)) {
            writer.write(generateTeksStruk(t));
        }
        return strukFile;
    }
}
