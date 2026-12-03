package com.sinarmart.pos.test;

import com.sinarmart.pos.model.Shift;

import java.util.ArrayList;
import java.util.List;

/**
 * Demo pembuktian Aturan 9:
 * pembukaan shift kedua oleh kasir yang sama ditolak selama shift
 * sebelumnya masih aktif.
 */
public class BuktiAturan9 {
    public static void main(String[] args) {
        List<Shift> daftarShift = new ArrayList<>();

        System.out.println("=================================================");
        System.out.println(" BUKTI ATURAN 9: SHIFT KEDUA KASIR SAMA DITOLAK");
        System.out.println("=================================================");
        System.out.println();

        System.out.println("[1] Rina membuka shift pertama");
        cobaBuka(daftarShift, "Rina");
        Shift shiftRina = new Shift("SHIFT-01", "Rina", 200000);
        daftarShift.add(shiftRina);
        System.out.println("    Shift SHIFT-01 aktif? " + shiftRina.isAktif());
        System.out.println();

        System.out.println("[2] Rina mencoba membuka shift kedua (masih ada shift aktif)");
        cobaBuka(daftarShift, "Rina");
        System.out.println();

        System.out.println("[3] Budi (kasir berbeda) membuka shift");
        cobaBuka(daftarShift, "Budi");
        System.out.println();

        System.out.println("[4] Shift Rina ditutup, lalu Rina membuka shift baru");
        shiftRina.tutupShift(200000);
        System.out.println("    Shift SHIFT-01 sekarang aktif? " + shiftRina.isAktif());
        cobaBuka(daftarShift, "Rina");
        System.out.println();

        System.out.println("KESIMPULAN: kasir yang sama hanya boleh punya SATU shift aktif.");
        System.out.println("=================================================");
    }

    private static void cobaBuka(List<Shift> daftarShift, String namaKasir) {
        try {
            Shift.validasiBukaShift(daftarShift, namaKasir);
            System.out.println("    Kasir \"" + namaKasir + "\" -> DIIZINKAN membuka shift");
        } catch (IllegalStateException e) {
            System.out.println("    Kasir \"" + namaKasir + "\" -> DITOLAK");
            System.out.println("    Pesan: " + e.getMessage());
        }
    }
}
