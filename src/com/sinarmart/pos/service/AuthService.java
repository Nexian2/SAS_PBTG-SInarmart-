package com.sinarmart.pos.service;

import com.sinarmart.pos.model.Pengguna;
import com.sinarmart.pos.model.Peran;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;

/**
 * Login berbasis tabel {@code pengguna} di MySQL.
 * Akun demo bawaan mencakup keempat aktor: kasir, admin gudang, pemilik, dan pemasok.
 * Kata sandi disimpan sebagai hash SHA-256, bukan teks biasa.
 */
public final class AuthService {
    private static final String[][] AKUN_BAWAAN = {
        // username, nama, kata sandi, peran, id pemasok (sesuai aktor pada lembar UAT)
        {"kasir1",   "Kasir 1",              "kasir123",   "KASIR",        null},
        {"gudang1",  "Admin Gudang",         "gudang123",  "ADMIN_GUDANG", null},
        {"owner",    "Pemilik Toko",         "owner123",   "PEMILIK",      null},
        {"pemasok1", "CV Sumber Rezeki",     "pemasok123", "PEMASOK",      "PMK-001"},
        {"pemasok2", "PT Duta Sembako",      "pemasok123", "PEMASOK",      "PMK-002"},
        // Akun lama tetap disediakan agar database yang sudah dipakai tidak
        // kehilangan akses ketika aplikasi diperbarui.
        {"rina",     "Rina",                 "123456",     "KASIR",        null},
        {"budi",     "Budi",                 "123456",     "KASIR",        null},
        {"admin",    "Admin Gudang",         "admin123",   "ADMIN_GUDANG", null},
        {"pemilik",  "Pemilik Toko",         "pemilik123", "PEMILIK",      null},
    };

    private AuthService() {
    }

    /**
     * Mengisi akun bawaan hanya jika username belum ada.
     * Dipanggil sekali setelah database diinisialisasi, sebelum login.
     */
    public static void siapkanAkunBawaan() {
        for (String[] akun : AKUN_BAWAAN) {
            String username = akun[0];
            if (!DatabaseLokal.adaPengguna(username)) {
                DatabaseLokal.tambahPengguna(new Pengguna(
                    username, akun[1], hash(akun[2]), Peran.dari(akun[3]), true, akun[4]));
            }
        }
    }

    /**
     * @return akun yang cocok dan aktif, atau null jika username/password salah.
     */
    public static Pengguna login(String username, String kataSandi) {
        if (username == null || kataSandi == null) {
            return null;
        }
        Pengguna akun = DatabaseLokal.cariPengguna(username.trim().toLowerCase(Locale.ROOT));
        if (akun == null || !akun.isAktif()) {
            return null;
        }
        return akun.getKataSandiHash().equals(hash(kataSandi)) ? akun : null;
    }

    public static String hash(String teks) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hasil = digest.digest(teks.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hasil) {
                sb.append(String.format("%02x", b & 0xff));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException("Gagal membuat hash kata sandi", e);
        }
    }
}