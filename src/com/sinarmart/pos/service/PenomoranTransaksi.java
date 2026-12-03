package com.sinarmart.pos.service;

import com.sinarmart.pos.model.Transaksi;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Aturan 5: pembuatan nomor transaksi otomatis berurutan per tanggal,
 * dengan format TRX-yyyymmdd-nnnn.
 */
public final class PenomoranTransaksi {
    private static final DateTimeFormatter TANGGAL = DateTimeFormatter.BASIC_ISO_DATE;

    private PenomoranTransaksi() {
    }

    /**
     * Menghitung nomor berikutnya untuk tanggal tertentu berdasarkan nomor
     * terbesar yang sudah ada pada tanggal tersebut. Nomor selalu mulai
     * dari 0001 setiap hari dan naik satu untuk transaksi berikutnya.
     */
    public static String berikutnya(List<Transaksi> daftarTransaksi, LocalDate tanggal) {
        String prefix = "TRX-" + tanggal.format(TANGGAL) + "-";

        int nomorTerakhir = 0;
        if (daftarTransaksi != null) {
            for (Transaksi t : daftarTransaksi) {
                String id = t != null ? t.getIdTransaksi() : null;
                if (id != null && id.startsWith(prefix)) {
                    try {
                        int nomor = Integer.parseInt(id.substring(prefix.length()));
                        nomorTerakhir = Math.max(nomorTerakhir, nomor);
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }
        return String.format("%s%04d", prefix, nomorTerakhir + 1);
    }
}
