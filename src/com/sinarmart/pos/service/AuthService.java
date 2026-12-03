package com.sinarmart.pos.service;

import com.sinarmart.pos.model.Pengguna;
import com.sinarmart.pos.model.Peran;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;

/**
 * Login berbasis tabel {@code pengguna} di MySQL.
 * Akun demo bawaan mencakup ketiga aktor: kasir, admin gudang, dan pemilik.
 * Kata sandi disimpan sebagai hash SHA-256, bukan teks biasa.
 */
public final class AuthService {
    private static final String[][] AKUN_BAWAAN = {
        // username, nama, kata sandi, peran
        {"rina",    "Rina",          "123456",       "KASIR"},
        {"budi",    "Budi",          "123456",       "KASIR"},
        {"admin",   "Admin Gudang",  "admin123",     "ADMIN_GUDANG"},
        {"pemilik", "Pemilik Toko",  "pemilik123",   "PEMILIK"},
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
                    username, akun[1], hash(akun[2]), Peran.dari(akun[3]), true));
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