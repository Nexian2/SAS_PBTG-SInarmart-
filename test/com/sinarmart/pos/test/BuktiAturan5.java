package com.sinarmart.pos.test;

import com.sinarmart.pos.model.Transaksi;
import com.sinarmart.pos.service.PenomoranTransaksi;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Demo pembuktian Aturan 5:
 * nomor transaksi otomatis berurutan per tanggal (TRX-yyyymmdd-nnnn).
 */
public class BuktiAturan5 {
    public static void main(String[] args) {
        LocalDate hariIni = LocalDate.of(2026, 12, 3);

        System.out.println("=================================================");
        System.out.println(" BUKTI ATURAN 5: NOMOR TRANSAKSI OTOMATIS BERURUTAN");
        System.out.println("=================================================");
        System.out.println();

        List<Transaksi> daftar = new ArrayList<>();

        System.out.println("[1] Hari masih kosong -> nomor pertama");
        String no1 = PenomoranTransaksi.berikutnya(daftar, hariIni);
        System.out.println("    Nomor dibuat : " + no1);
        daftar.add(new Transaksi(no1, "Rina"));

        System.out.println();
        System.out.println("[2] Transaksi berikutnya -> nomor naik satu");
        String no2 = PenomoranTransaksi.berikutnya(daftar, hariIni);
        System.out.println("    Nomor dibuat : " + no2);
        daftar.add(new Transaksi(no2, "Rina"));

        System.out.println();
        System.out.println("[3] Dua transaksi berurutan:");
        System.out.println("    " + daftar.get(0).getIdTransaksi());
        System.out.println("    " + daftar.get(1).getIdTransaksi());

        System.out.println();
        System.out.println("[4] Ganti hari -> nomor mulai dari 0001 lagi");
        List<Transaksi> besok = new ArrayList<>(daftar);
        String noBesok = PenomoranTransaksi.berikutnya(besok, hariIni.plusDays(1));
        System.out.println("    Nomor besok  : " + noBesok);

        System.out.println();
        System.out.println("[5] Nomor lama (kemarin) tidak memengaruhi hari ini");
        List<Transaksi> campur = new ArrayList<>();
        campur.add(new Transaksi("TRX-20261202-0007", "Budi"));
        System.out.println("    Nomor hari ini: "
            + PenomoranTransaksi.berikutnya(campur, hariIni));

        System.out.println();
        System.out.println("KESIMPULAN: format TRX-yyyymmdd-nnnn dan berurutan per hari;");
        System.out.println("contoh dua transaksi pertama: " + no1 + " dan " + no2 + ".");
        System.out.println("=================================================");
    }
}
