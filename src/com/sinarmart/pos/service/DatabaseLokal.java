package com.sinarmart.pos.service;

import com.sinarmart.pos.model.Barang;
import com.sinarmart.pos.model.DetailPesanan;
import com.sinarmart.pos.model.DetailRetur;
import com.sinarmart.pos.model.DetailTransaksi;
import com.sinarmart.pos.model.Pembayaran;
import com.sinarmart.pos.model.PembayaranNonTunai;
import com.sinarmart.pos.model.PembayaranTunai;
import com.sinarmart.pos.model.Pemasok;
import com.sinarmart.pos.model.Pengguna;
import com.sinarmart.pos.model.Peran;
import com.sinarmart.pos.model.PesananPembelian;
import com.sinarmart.pos.model.Retur;
import com.sinarmart.pos.model.Shift;
import com.sinarmart.pos.model.Transaksi;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * Lapisan penyimpanan lokal berbasis MySQL (driver JDBC MySQL Connector/J).
 * Kredensial dibaca dari db.properties (opsional). Default: host localhost,
 * port 3306, user root, password kosong, database sinarmart (khas XAMPP/LAMP).
 */
public class DatabaseLokal {
    private static String host = "localhost";
    private static int port = 3306;
    private static String user = "root";
    private static String password = "";
    private static String database = "sinarmart";

    public static synchronized void inisialisasi(String baseDir) {
        muatKonfigurasi(new File(baseDir, "db.properties"));

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("Driver MySQL tidak ditemukan. Pastikan lib/mysql-connector-*.jar ada di classpath.", e);
        }

        String urlTanpaDb = "jdbc:mysql://" + host + ":" + port
            + "/?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Jakarta";

        try (Connection c = DriverManager.getConnection(urlTanpaDb, user, password);
             Statement s = c.createStatement()) {
            s.executeUpdate("CREATE DATABASE IF NOT EXISTS `" + database + "` " +
                "CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
        } catch (SQLException e) {
            throw new RuntimeException("Gagal konek ke MySQL " + host + ":" + port
                + ". Pastikan MySQL (XAMPP/LAMP) sudah berjalan dan kredensial di db.properties benar.\n"
                + "Detail: " + e.getMessage(), e);
        }

        try (Connection c = koneksi(); Statement s = c.createStatement()) {
            s.executeUpdate("CREATE TABLE IF NOT EXISTS barang (" +
                "kode_barang VARCHAR(32) PRIMARY KEY, " +
                "nama_barang VARCHAR(128) NOT NULL, " +
                "kategori VARCHAR(64), " +
                "satuan VARCHAR(32), " +
                "harga_beli DOUBLE NOT NULL, " +
                "harga_jual DOUBLE NOT NULL, " +
                "stok INT NOT NULL, " +
                "stok_minimum INT NOT NULL, " +
                "aktif TINYINT NOT NULL DEFAULT 1" +
                ") ENGINE=InnoDB");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS transaksi (" +
                "id_transaksi VARCHAR(64) PRIMARY KEY, " +
                "idempotency_key VARCHAR(64) NOT NULL UNIQUE, " +
                "waktu_transaksi DATETIME NOT NULL, " +
                "nama_kasir VARCHAR(64), " +
                "subtotal DOUBLE, " +
                "diskon DOUBLE, " +
                "total_akhir DOUBLE, " +
                "lunas TINYINT, " +
                "status_kirim VARCHAR(32), " +
                "metode VARCHAR(32), " +
                "jumlah_bayar DOUBLE, " +
                "diduga_duplikat TINYINT NOT NULL DEFAULT 0, " +
                "alasan_duplikat VARCHAR(255) NULL, " +
                "jejak_duplikat TEXT NULL" +
                ") ENGINE=InnoDB");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS detail_transaksi (" +
                "id INT AUTO_INCREMENT PRIMARY KEY, " +
                "id_transaksi VARCHAR(64) NOT NULL, " +
                "kode_barang VARCHAR(32) NOT NULL, " +
                "jumlah INT NOT NULL, " +
                "harga_satuan DOUBLE NOT NULL, " +
                "harga_beli DOUBLE NULL, " +
                "INDEX idx_detail_transaksi (id_transaksi)" +
                ") ENGINE=InnoDB");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS shift (" +
                "id_shift VARCHAR(64) PRIMARY KEY, " +
                "nama_kasir VARCHAR(64), " +
                "nomor_shift INT NOT NULL DEFAULT 1, " +
                "waktu_buka DATETIME, " +
                "waktu_tutup DATETIME NULL, " +
                "modal_awal DOUBLE, " +
                "total_penjualan_tunai DOUBLE, " +
                "total_penjualan_non_tunai DOUBLE, " +
                "uang_fisik_laci DOUBLE, " +
                "selisih DOUBLE, " +
                "pengeluaran_kas DOUBLE NOT NULL DEFAULT 0, " +
                "catatan_tutup VARCHAR(255) NULL, " +
                "perlu_klarifikasi TINYINT NOT NULL DEFAULT 0, " +
                "aktif TINYINT" +
                ") ENGINE=InnoDB");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS pengguna (" +
                "username VARCHAR(64) PRIMARY KEY, " +
                "nama VARCHAR(128) NOT NULL, " +
                "kata_sandi_hash VARCHAR(128) NOT NULL, " +
                "peran VARCHAR(32) NOT NULL, " +
                "aktif TINYINT NOT NULL DEFAULT 1, " +
                "pemasok_id VARCHAR(32) NULL" +
                ") ENGINE=InnoDB");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS pemasok (" +
                "id_pemasok VARCHAR(32) PRIMARY KEY, " +
                "nama VARCHAR(128) NOT NULL, " +
                "telepon VARCHAR(32), " +
                "alamat VARCHAR(255), " +
                "aktif TINYINT NOT NULL DEFAULT 1" +
                ") ENGINE=InnoDB");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS pesanan_pembelian (" +
                "id_pesanan VARCHAR(32) PRIMARY KEY, " +
                "id_pemasok VARCHAR(32) NOT NULL, " +
                "nama_pemasok VARCHAR(128), " +
                "waktu_pesanan DATETIME NOT NULL, " +
                "waktu_terima DATETIME NULL, " +
                "status VARCHAR(32) NOT NULL, " +
                "metode_pembayaran VARCHAR(32) NULL, " +
                "jatuh_tempo DATE NULL, " +
                "dibayar TINYINT NOT NULL DEFAULT 0, " +
                "waktu_bayar DATETIME NULL" +
                ") ENGINE=InnoDB");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS detail_pesanan (" +
                "id INT AUTO_INCREMENT PRIMARY KEY, " +
                "id_pesanan VARCHAR(32) NOT NULL, " +
                "kode_barang VARCHAR(32) NOT NULL, " +
                "jumlah INT NOT NULL, " +
                "jumlah_diterima INT NOT NULL DEFAULT 0, " +
                "jumlah_rusak INT NOT NULL DEFAULT 0, " +
                "rusak_diverifikasi TINYINT NOT NULL DEFAULT 0, " +
                "harga_beli DOUBLE NOT NULL, " +
                "INDEX idx_detail_pesanan (id_pesanan)" +
                ") ENGINE=InnoDB");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS retur (" +
                "id_retur VARCHAR(32) PRIMARY KEY, " +
                "id_transaksi VARCHAR(64) NOT NULL, " +
                "waktu DATETIME NOT NULL, " +
                "nama_kasir VARCHAR(64), " +
                "alasan VARCHAR(255), " +
                "status VARCHAR(32) NOT NULL, " +
                "total_kembali DOUBLE NOT NULL DEFAULT 0, " +
                "kerugian DOUBLE NOT NULL DEFAULT 0, " +
                "INDEX idx_retur_transaksi (id_transaksi)" +
                ") ENGINE=InnoDB");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS detail_retur (" +
                "id INT AUTO_INCREMENT PRIMARY KEY, " +
                "id_retur VARCHAR(32) NOT NULL, " +
                "kode_barang VARCHAR(32) NOT NULL, " +
                "jumlah INT NOT NULL, " +
                "kondisi VARCHAR(16) NOT NULL, " +
                "harga_satuan DOUBLE NOT NULL, " +
                "INDEX idx_detail_retur (id_retur)" +
                ") ENGINE=InnoDB");
        } catch (SQLException e) {
            throw new RuntimeException("Gagal membuat tabel database: " + e.getMessage(), e);
        }

        // Migrasi ringan untuk database yang dibuat oleh versi aplikasi lama.
        try (Connection c = koneksi()) {
            pastikanKolom(c, "pengguna", "pemasok_id", "VARCHAR(32) NULL");
            pastikanKolom(c, "detail_transaksi", "harga_beli", "DOUBLE NULL");
            pastikanKolom(c, "shift", "nomor_shift", "INT NOT NULL DEFAULT 1");
            pastikanKolom(c, "shift", "pengeluaran_kas", "DOUBLE NOT NULL DEFAULT 0");
            pastikanKolom(c, "shift", "catatan_tutup", "VARCHAR(255) NULL");
            pastikanKolom(c, "shift", "perlu_klarifikasi", "TINYINT NOT NULL DEFAULT 0");
            pastikanKolom(c, "transaksi", "diduga_duplikat", "TINYINT NOT NULL DEFAULT 0");
            pastikanKolom(c, "transaksi", "alasan_duplikat", "VARCHAR(255) NULL");
            pastikanKolom(c, "transaksi", "jejak_duplikat", "TEXT NULL");
            pastikanKolom(c, "detail_pesanan", "jumlah_rusak", "INT NOT NULL DEFAULT 0");
            pastikanKolom(c, "detail_pesanan", "rusak_diverifikasi", "TINYINT NOT NULL DEFAULT 0");
            try (Statement s = c.createStatement()) {
                s.executeUpdate("UPDATE detail_transaksi dt JOIN barang b " +
                    "ON b.kode_barang = dt.kode_barang SET dt.harga_beli = b.harga_beli " +
                    "WHERE dt.harga_beli IS NULL OR dt.harga_beli = 0");
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal memigrasikan tabel database: " + e.getMessage(), e);
        }
    }

    private static void pastikanKolom(Connection c, String tabel, String kolom,
                                      String definisi) throws SQLException {
        boolean ada = false;
        try (ResultSet r = c.getMetaData().getColumns(c.getCatalog(), null, tabel, kolom)) {
            if (r.next()) {
                ada = true;
            }
        }
        if (!ada) {
            try (Statement s = c.createStatement()) {
                s.executeUpdate("ALTER TABLE " + tabel + " ADD COLUMN " + kolom + " " + definisi);
            }
        }
    }

    private static void muatKonfigurasi(File file) {
        if (file == null || !file.exists()) {
            return;
        }
        Properties p = new Properties();
        try (FileInputStream in = new FileInputStream(file)) {
            p.load(in);
        } catch (IOException e) {
            System.err.println("Gagal membaca db.properties: " + e.getMessage());
            return;
        }
        host = p.getProperty("host", host).trim();
        try {
            port = Integer.parseInt(p.getProperty("port", String.valueOf(port)).trim());
        } catch (NumberFormatException ignored) {}
        user = p.getProperty("user", user).trim();
        password = p.getProperty("password", password);
        database = p.getProperty("database", database).trim();
    }

    private static Connection koneksi() throws SQLException {
        String url = "jdbc:mysql://" + host + ":" + port + "/" + database
            + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Jakarta";
        return DriverManager.getConnection(url, user, password);
    }

    public static int jumlahBarang() {
        try (Connection c = koneksi(); Statement s = c.createStatement();
             ResultSet r = s.executeQuery("SELECT COUNT(*) FROM barang")) {
            return r.next() ? r.getInt(1) : 0;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public static int jumlahPengguna() {
        try (Connection c = koneksi(); Statement s = c.createStatement();
             ResultSet r = s.executeQuery("SELECT COUNT(*) FROM pengguna")) {
            return r.next() ? r.getInt(1) : 0;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menghitung pengguna: " + e.getMessage(), e);
        }
    }

    public static List<Pengguna> muatPengguna() {
        List<Pengguna> list = new ArrayList<>();
        try (Connection c = koneksi(); Statement s = c.createStatement();
             ResultSet r = s.executeQuery("SELECT * FROM pengguna ORDER BY peran, username")) {
            while (r.next()) {
                list.add(new Pengguna(
                    r.getString("username"),
                    r.getString("nama"),
                    r.getString("kata_sandi_hash"),
                    Peran.dari(r.getString("peran")),
                    r.getInt("aktif") != 0,
                    r.getString("pemasok_id")));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal memuat pengguna: " + e.getMessage(), e);
        }
        return list;
    }

    public static Pengguna cariPengguna(String username) {
        if (username == null || username.trim().isEmpty()) {
            return null;
        }
        try (Connection c = koneksi();
             PreparedStatement ps = c.prepareStatement(
                 "SELECT username, nama, kata_sandi_hash, peran, aktif, pemasok_id FROM pengguna " +
                 "WHERE LOWER(TRIM(username)) = LOWER(TRIM(?))")) {
            ps.setString(1, username);
            try (ResultSet r = ps.executeQuery()) {
                if (!r.next()) {
                    return null;
                }
                return new Pengguna(
                    r.getString("username"),
                    r.getString("nama"),
                    r.getString("kata_sandi_hash"),
                    Peran.dari(r.getString("peran")),
                    r.getInt("aktif") != 0,
                    r.getString("pemasok_id"));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal membaca akun pengguna: " + e.getMessage(), e);
        }
    }

    public static boolean adaPengguna(String username) {
        return cariPengguna(username) != null;
    }

    public static void tambahPengguna(Pengguna pengguna) {
        if (pengguna == null) {
            throw new IllegalArgumentException("Pengguna tidak boleh null");
        }
        try (Connection c = koneksi();
             PreparedStatement ps = c.prepareStatement(
                 "INSERT INTO pengguna (username, nama, kata_sandi_hash, peran, aktif, " +
                 "pemasok_id) VALUES (?,?,?,?,?,?)")) {
            ps.setString(1, pengguna.getUsername().trim().toLowerCase());
            ps.setString(2, pengguna.getNama());
            ps.setString(3, pengguna.getKataSandiHash());
            ps.setString(4, pengguna.getPeran().name());
            ps.setInt(5, pengguna.isAktif() ? 1 : 0);
            ps.setString(6, pengguna.getIdPemasok());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menambah pengguna \"" + pengguna.getUsername()
                + "\": " + e.getMessage(), e);
        }
    }

    /**
     * Aturan 9 di lapisan database: memastikan tidak ada shift aktif
     * lain dengan nama kasir yang sama, termasuk dari instance aplikasi lain.
     */
    public static boolean adaShiftAktif(String namaKasir) {
        if (namaKasir == null || namaKasir.trim().isEmpty()) {
            return false;
        }
        try (Connection c = koneksi();
             PreparedStatement ps = c.prepareStatement(
                 "SELECT COUNT(*) FROM shift WHERE aktif = 1 " +
                 "AND LOWER(TRIM(nama_kasir)) = LOWER(TRIM(?))")) {
            ps.setString(1, namaKasir);
            try (ResultSet r = ps.executeQuery()) {
                return r.next() && r.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal memeriksa shift aktif: " + e.getMessage(), e);
        }
    }

    public static List<Pemasok> muatPemasok() {
        List<Pemasok> list = new ArrayList<>();
        try (Connection c = koneksi(); Statement s = c.createStatement();
             ResultSet r = s.executeQuery("SELECT * FROM pemasok ORDER BY id_pemasok")) {
            while (r.next()) {
                list.add(Pemasok.pulihkan(
                    r.getString("id_pemasok"),
                    r.getString("nama"),
                    r.getString("telepon"),
                    r.getString("alamat"),
                    r.getInt("aktif") != 0));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal memuat pemasok: " + e.getMessage(), e);
        }
        return list;
    }

    public static void simpanPemasok(List<Pemasok> list) {
        try (Connection c = koneksi()) {
            c.setAutoCommit(false);
            try (Statement s = c.createStatement()) {
                s.executeUpdate("DELETE FROM pemasok");
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO pemasok (id_pemasok, nama, telepon, alamat, aktif) " +
                    "VALUES (?,?,?,?,?)")) {
                for (Pemasok p : list) {
                    ps.setString(1, p.getIdPemasok());
                    ps.setString(2, p.getNama());
                    ps.setString(3, p.getTelepon());
                    ps.setString(4, p.getAlamat());
                    ps.setInt(5, p.isAktif() ? 1 : 0);
                    ps.executeUpdate();
                }
            }
            c.commit();
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menyimpan pemasok: " + e.getMessage(), e);
        }
    }

    public static List<PesananPembelian> muatPesanan(List<Barang> daftarBarang) {
        List<PesananPembelian> hasil = new ArrayList<>();
        try (Connection c = koneksi()) {
            List<Object[]> header = new ArrayList<>();
            try (Statement s = c.createStatement();
                 ResultSet r = s.executeQuery(
                     "SELECT * FROM pesanan_pembelian ORDER BY waktu_pesanan")) {
                while (r.next()) {
                    Timestamp terima = r.getTimestamp("waktu_terima");
                    Timestamp bayar = r.getTimestamp("waktu_bayar");
                    java.sql.Date tempo = r.getDate("jatuh_tempo");
                    header.add(new Object[]{
                        r.getString("id_pesanan"),
                        r.getString("id_pemasok"),
                        r.getString("nama_pemasok"),
                        r.getTimestamp("waktu_pesanan"),
                        terima,
                        PesananPembelian.Status.valueOf(r.getString("status")),
                        r.getString("metode_pembayaran"),
                        tempo,
                        r.getInt("dibayar") != 0,
                        bayar
                    });
                }
            }

            for (Object[] h : header) {
                List<DetailPesanan> detail = new ArrayList<>();
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT kode_barang, jumlah, jumlah_diterima, jumlah_rusak, " +
                        "rusak_diverifikasi, harga_beli " +
                        "FROM detail_pesanan WHERE id_pesanan = ? ORDER BY id")) {
                    ps.setString(1, (String) h[0]);
                    try (ResultSet dr = ps.executeQuery()) {
                        while (dr.next()) {
                            Barang barang = cariBarang(daftarBarang, dr.getString("kode_barang"));
                            if (barang != null) {
                                detail.add(new DetailPesanan(
                                    barang,
                                    dr.getInt("jumlah"),
                                    dr.getInt("jumlah_diterima"),
                                    dr.getInt("jumlah_rusak"),
                                    dr.getInt("rusak_diverifikasi") != 0,
                                    dr.getDouble("harga_beli")));
                            }
                        }
                    }
                }

                Timestamp waktuPesanan = (Timestamp) h[3];
                Timestamp waktuTerima = (Timestamp) h[4];
                java.sql.Date tempo = (java.sql.Date) h[7];
                Timestamp waktuBayar = (Timestamp) h[9];
                hasil.add(PesananPembelian.pulihkan(
                    (String) h[0], (String) h[1], (String) h[2],
                    waktuPesanan != null ? waktuPesanan.toLocalDateTime() : null,
                    waktuTerima != null ? waktuTerima.toLocalDateTime() : null,
                    (PesananPembelian.Status) h[5], detail,
                    (String) h[6],
                    tempo != null ? tempo.toLocalDate() : null,
                    (Boolean) h[8],
                    waktuBayar != null ? waktuBayar.toLocalDateTime() : null));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal memuat pesanan pembelian: " + e.getMessage(), e);
        }
        return hasil;
    }

    public static void simpanPesanan(List<PesananPembelian> list) {
        try (Connection c = koneksi()) {
            c.setAutoCommit(false);
            try (Statement s = c.createStatement()) {
                s.executeUpdate("DELETE FROM detail_pesanan");
                s.executeUpdate("DELETE FROM pesanan_pembelian");
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO pesanan_pembelian (id_pesanan, id_pemasok, nama_pemasok, " +
                    "waktu_pesanan, waktu_terima, status, metode_pembayaran, jatuh_tempo, " +
                    "dibayar, waktu_bayar) VALUES (?,?,?,?,?,?,?,?,?,?)");
                 PreparedStatement pd = c.prepareStatement(
                    "INSERT INTO detail_pesanan (id_pesanan, kode_barang, jumlah, " +
                    "jumlah_diterima, jumlah_rusak, rusak_diverifikasi, harga_beli) " +
                    "VALUES (?,?,?,?,?,?,?)")) {
                for (PesananPembelian p : list) {
                    ps.setString(1, p.getIdPesanan());
                    ps.setString(2, p.getIdPemasok());
                    ps.setString(3, p.getNamaPemasok());
                    ps.setTimestamp(4, Timestamp.valueOf(p.getWaktuPesanan()));
                    if (p.getWaktuTerima() != null) {
                        ps.setTimestamp(5, Timestamp.valueOf(p.getWaktuTerima()));
                    } else {
                        ps.setNull(5, java.sql.Types.TIMESTAMP);
                    }
                    ps.setString(6, p.getStatus().name());
                    ps.setString(7, p.getMetodePembayaran());
                    if (p.getJatuhTempo() != null) {
                        ps.setDate(8, java.sql.Date.valueOf(p.getJatuhTempo()));
                    } else {
                        ps.setNull(8, java.sql.Types.DATE);
                    }
                    ps.setInt(9, p.isDibayar() ? 1 : 0);
                    if (p.getWaktuBayar() != null) {
                        ps.setTimestamp(10, Timestamp.valueOf(p.getWaktuBayar()));
                    } else {
                        ps.setNull(10, java.sql.Types.TIMESTAMP);
                    }
                    ps.executeUpdate();

                    for (DetailPesanan d : p.getDaftarDetail()) {
                        pd.setString(1, p.getIdPesanan());
                        pd.setString(2, d.getBarang().getKodeBarang());
                        pd.setInt(3, d.getJumlah());
                        pd.setInt(4, d.getJumlahDiterima());
                        pd.setInt(5, d.getJumlahRusak());
                        pd.setInt(6, d.isRusakDiverifikasi() ? 1 : 0);
                        pd.setDouble(7, d.getHargaBeli());
                        pd.executeUpdate();
                    }
                }
            }
            c.commit();
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menyimpan pesanan pembelian: " + e.getMessage(), e);
        }
    }

    public static List<Retur> muatRetur(List<Barang> daftarBarang) {
        List<Retur> hasil = new ArrayList<>();
        try (Connection c = koneksi()) {
            List<Object[]> header = new ArrayList<>();
            try (Statement s = c.createStatement();
                 ResultSet r = s.executeQuery("SELECT * FROM retur ORDER BY waktu")) {
                while (r.next()) {
                    header.add(new Object[]{
                        r.getString("id_retur"),
                        r.getString("id_transaksi"),
                        r.getTimestamp("waktu"),
                        r.getString("nama_kasir"),
                        r.getString("alasan"),
                        Retur.Status.valueOf(r.getString("status"))
                    });
                }
            }

            for (Object[] h : header) {
                List<DetailRetur> detail = new ArrayList<>();
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT kode_barang, jumlah, kondisi, harga_satuan " +
                        "FROM detail_retur WHERE id_retur = ? ORDER BY id")) {
                    ps.setString(1, (String) h[0]);
                    try (ResultSet dr = ps.executeQuery()) {
                        while (dr.next()) {
                            Barang barang = cariBarang(daftarBarang, dr.getString("kode_barang"));
                            if (barang != null) {
                                detail.add(new DetailRetur(
                                    barang,
                                    dr.getInt("jumlah"),
                                    DetailRetur.Kondisi.valueOf(dr.getString("kondisi")),
                                    dr.getDouble("harga_satuan")));
                            }
                        }
                    }
                }
                Timestamp waktu = (Timestamp) h[2];
                hasil.add(Retur.pulihkan(
                    (String) h[0], (String) h[1],
                    waktu != null ? waktu.toLocalDateTime() : null,
                    (String) h[3], (String) h[4], (Retur.Status) h[5], detail));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal memuat retur: " + e.getMessage(), e);
        }
        return hasil;
    }

    public static void simpanRetur(List<Retur> list) {
        try (Connection c = koneksi()) {
            c.setAutoCommit(false);
            try (Statement s = c.createStatement()) {
                s.executeUpdate("DELETE FROM detail_retur");
                s.executeUpdate("DELETE FROM retur");
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO retur (id_retur, id_transaksi, waktu, nama_kasir, alasan, " +
                    "status, total_kembali, kerugian) VALUES (?,?,?,?,?,?,?,?)");
                 PreparedStatement pd = c.prepareStatement(
                    "INSERT INTO detail_retur (id_retur, kode_barang, jumlah, kondisi, " +
                    "harga_satuan) VALUES (?,?,?,?,?)")) {
                for (Retur r : list) {
                    ps.setString(1, r.getIdRetur());
                    ps.setString(2, r.getIdTransaksi());
                    ps.setTimestamp(3, Timestamp.valueOf(r.getWaktu()));
                    ps.setString(4, r.getNamaKasir());
                    ps.setString(5, r.getAlasan());
                    ps.setString(6, r.getStatus().name());
                    ps.setDouble(7, r.getTotalKembali());
                    ps.setDouble(8, r.getKerugian());
                    ps.executeUpdate();

                    for (DetailRetur d : r.getDaftarDetail()) {
                        pd.setString(1, r.getIdRetur());
                        pd.setString(2, d.getBarang().getKodeBarang());
                        pd.setInt(3, d.getJumlah());
                        pd.setString(4, d.getKondisi().name());
                        pd.setDouble(5, d.getHargaSatuan());
                        pd.executeUpdate();
                    }
                }
            }
            c.commit();
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menyimpan retur: " + e.getMessage(), e);
        }
    }

    public static List<Barang> muatBarang() {
        List<Barang> list = new ArrayList<>();
        try (Connection c = koneksi(); Statement s = c.createStatement();
             ResultSet r = s.executeQuery("SELECT * FROM barang ORDER BY kode_barang")) {
            while (r.next()) {
                Barang b = new Barang(
                    r.getString("kode_barang"),
                    r.getString("nama_barang"),
                    r.getString("kategori"),
                    r.getString("satuan"),
                    r.getDouble("harga_beli"),
                    r.getDouble("harga_jual"),
                    r.getInt("stok"),
                    r.getInt("stok_minimum"));
                b.setAktif(r.getInt("aktif") != 0);
                list.add(b);
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return list;
    }

    public static void simpanBarang(List<Barang> list) {
        try (Connection c = koneksi()) {
            c.setAutoCommit(false);
            try (Statement s = c.createStatement()) {
                s.executeUpdate("DELETE FROM barang");
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO barang (kode_barang, nama_barang, kategori, satuan, harga_beli, " +
                    "harga_jual, stok, stok_minimum, aktif) VALUES (?,?,?,?,?,?,?,?,?)")) {
                for (Barang b : list) {
                    ps.setString(1, b.getKodeBarang());
                    ps.setString(2, b.getNamaBarang());
                    ps.setString(3, b.getKategori());
                    ps.setString(4, b.getSatuan());
                    ps.setDouble(5, b.getHargaBeli());
                    ps.setDouble(6, b.getHargaJual());
                    ps.setInt(7, b.getStok());
                    ps.setInt(8, b.getStokMinimum());
                    ps.setInt(9, b.isAktif() ? 1 : 0);
                    ps.executeUpdate();
                }
            }
            c.commit();
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menyimpan barang: " + e.getMessage(), e);
        }
    }

    public static List<Transaksi> muatTransaksi(List<Barang> daftarBarang) {
        List<Transaksi> hasil = new ArrayList<>();
        try (Connection c = koneksi()) {
            List<Object[]> baris = new ArrayList<>();
            try (Statement s = c.createStatement();
                 ResultSet r = s.executeQuery("SELECT * FROM transaksi ORDER BY waktu_transaksi")) {
                while (r.next()) {
                    baris.add(new Object[]{
                        r.getString("id_transaksi"),
                        r.getString("idempotency_key"),
                        r.getTimestamp("waktu_transaksi"),
                        r.getString("nama_kasir"),
                        r.getString("status_kirim"),
                        r.getInt("lunas") != 0,
                        r.getString("metode"),
                        r.getDouble("jumlah_bayar"),
                        r.getDouble("subtotal"),
                        r.getDouble("diskon"),
                        r.getDouble("total_akhir"),
                        r.getInt("diduga_duplikat") != 0,
                        r.getString("alasan_duplikat"),
                        r.getString("jejak_duplikat")
                    });
                }
            }

            for (Object[] b : baris) {
                String id = (String) b[0];
                List<DetailTransaksi> details = new ArrayList<>();
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT kode_barang, jumlah, harga_satuan, harga_beli FROM detail_transaksi " +
                        "WHERE id_transaksi = ? ORDER BY id")) {
                    ps.setString(1, id);
                    try (ResultSet dr = ps.executeQuery()) {
                        while (dr.next()) {
                            Barang barang = cariBarang(daftarBarang, dr.getString("kode_barang"));
                            if (barang != null) {
                                details.add(new DetailTransaksi(
                                    barang, dr.getInt("jumlah"), dr.getDouble("harga_satuan"),
                                    dr.getDouble("harga_beli")));
                            }
                        }
                    }
                }

                double totalAkhir = (Double) b[10];
                String metode = (String) b[6];
                Pembayaran pembayaran = null;
                if (metode != null && !metode.isEmpty()) {
                    if ("Tunai".equalsIgnoreCase(metode)) {
                        pembayaran = new PembayaranTunai(totalAkhir, (Double) b[7]);
                    } else {
                        pembayaran = new PembayaranNonTunai(metode, totalAkhir, "REF-" + id);
                    }
                }

                Timestamp ts = (Timestamp) b[2];
                java.time.LocalDateTime waktu = ts != null ? ts.toLocalDateTime() : java.time.LocalDateTime.now();

                Transaksi t = Transaksi.pulihkan(
                    id, (String) b[1], waktu, (String) b[3],
                    Transaksi.StatusKirim.valueOf((String) b[4]), (Boolean) b[5],
                    pembayaran, details,
                    (Double) b[8], (Double) b[9], totalAkhir);
                t.pulihkanTandaDuplikat((Boolean) b[11], (String) b[12], (String) b[13]);
                hasil.add(t);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal memuat transaksi: " + e.getMessage(), e);
        }
        return hasil;
    }

    public static void simpanTransaksi(List<Transaksi> list) {
        try (Connection c = koneksi()) {
            c.setAutoCommit(false);
            try (Statement s = c.createStatement()) {
                s.executeUpdate("DELETE FROM detail_transaksi");
                s.executeUpdate("DELETE FROM transaksi");
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO transaksi (id_transaksi, idempotency_key, waktu_transaksi, " +
                    "nama_kasir, subtotal, diskon, total_akhir, lunas, status_kirim, metode, jumlah_bayar, " +
                    "diduga_duplikat, alasan_duplikat, jejak_duplikat) " +
                    "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)");
                 PreparedStatement pd = c.prepareStatement(
                    "INSERT INTO detail_transaksi (id_transaksi, kode_barang, jumlah, " +
                    "harga_satuan, harga_beli) VALUES (?,?,?,?,?)")) {
                for (Transaksi t : list) {
                    ps.setString(1, t.getIdTransaksi());
                    ps.setString(2, t.getIdempotencyKey());
                    ps.setTimestamp(3, Timestamp.valueOf(t.getWaktuTransaksi()));
                    ps.setString(4, t.getNamaKasir());
                    ps.setDouble(5, t.getSubtotal());
                    ps.setDouble(6, t.getDiskon());
                    ps.setDouble(7, t.getTotalAkhir());
                    ps.setInt(8, t.isLunas() ? 1 : 0);
                    ps.setString(9, t.getStatusKirim().name());
                    if (t.getPembayaran() != null) {
                        ps.setString(10, t.getPembayaran().getMetode());
                        ps.setDouble(11, t.getPembayaran().getJumlahBayar());
                    } else {
                        ps.setString(10, null);
                        ps.setDouble(11, 0);
                    }
                    ps.setInt(12, t.isDidugaDuplikat() ? 1 : 0);
                    ps.setString(13, t.getAlasanDuplikat());
                    ps.setString(14, t.getJejakDuplikat());
                    ps.executeUpdate();

                    for (DetailTransaksi d : t.getDaftarDetail()) {
                        pd.setString(1, t.getIdTransaksi());
                        pd.setString(2, d.getBarang().getKodeBarang());
                        pd.setInt(3, d.getJumlah());
                        pd.setDouble(4, d.getHargaSatuan());
                        pd.setDouble(5, d.getHargaBeli());
                        pd.executeUpdate();
                    }
                }
            }
            c.commit();
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menyimpan transaksi: " + e.getMessage(), e);
        }
    }

    /**
     * Menyimpan metadata penandaan "diduga duplikat" saja. Baris transaksi dan
     * nominalnya tidak dihapus atau ditulis ulang.
     */
    public static void simpanTandaDuplikat(Transaksi t) {
        if (t == null) {
            throw new IllegalArgumentException("Transaksi tidak boleh kosong");
        }
        try (Connection c = koneksi();
             PreparedStatement ps = c.prepareStatement(
                 "UPDATE transaksi SET diduga_duplikat = ?, alasan_duplikat = ?, " +
                 "jejak_duplikat = ? WHERE id_transaksi = ?")) {
            ps.setInt(1, t.isDidugaDuplikat() ? 1 : 0);
            ps.setString(2, t.getAlasanDuplikat());
            ps.setString(3, t.getJejakDuplikat());
            ps.setString(4, t.getIdTransaksi());
            if (ps.executeUpdate() == 0) {
                throw new IllegalStateException("Transaksi tidak ditemukan di database");
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menyimpan penandaan duplikat: "
                + e.getMessage(), e);
        }
    }

    public static List<Shift> muatShift() {
        List<Shift> list = new ArrayList<>();
        try (Connection c = koneksi(); Statement s = c.createStatement();
             ResultSet r = s.executeQuery("SELECT * FROM shift ORDER BY waktu_buka")) {
            while (r.next()) {
                Timestamp buka = r.getTimestamp("waktu_buka");
                Timestamp tutup = r.getTimestamp("waktu_tutup");
                list.add(Shift.pulihkan(
                    r.getString("id_shift"),
                    r.getString("nama_kasir"),
                    r.getInt("nomor_shift"),
                    buka != null ? buka.toLocalDateTime() : java.time.LocalDateTime.now(),
                    tutup != null ? tutup.toLocalDateTime() : null,
                    r.getDouble("modal_awal"),
                    r.getDouble("total_penjualan_tunai"),
                    r.getDouble("total_penjualan_non_tunai"),
                    r.getDouble("uang_fisik_laci"),
                    r.getDouble("selisih"),
                    r.getDouble("pengeluaran_kas"),
                    r.getString("catatan_tutup"),
                    r.getInt("perlu_klarifikasi") != 0,
                    r.getInt("aktif") != 0));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal memuat shift: " + e.getMessage(), e);
        }
        return list;
    }

    public static void simpanShift(List<Shift> list) {
        try (Connection c = koneksi()) {
            c.setAutoCommit(false);
            try (Statement s = c.createStatement()) {
                s.executeUpdate("DELETE FROM shift");
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO shift (id_shift, nama_kasir, nomor_shift, waktu_buka, " +
                    "waktu_tutup, modal_awal, total_penjualan_tunai, total_penjualan_non_tunai, " +
                    "uang_fisik_laci, selisih, pengeluaran_kas, catatan_tutup, perlu_klarifikasi, aktif) " +
                    "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)")) {
                for (Shift sh : list) {
                    ps.setString(1, sh.getIdShift());
                    ps.setString(2, sh.getNamaKasir());
                    ps.setInt(3, sh.getNomorShift());
                    ps.setTimestamp(4, Timestamp.valueOf(sh.getWaktuBuka()));
                    if (sh.getWaktuTutup() != null) {
                        ps.setTimestamp(5, Timestamp.valueOf(sh.getWaktuTutup()));
                    } else {
                        ps.setNull(5, java.sql.Types.TIMESTAMP);
                    }
                    ps.setDouble(6, sh.getModalAwal());
                    ps.setDouble(7, sh.getTotalPenjualanTunai());
                    ps.setDouble(8, sh.getTotalPenjualanNonTunai());
                    ps.setDouble(9, sh.getUangFisikLaci());
                    ps.setDouble(10, sh.getSelisih());
                    ps.setDouble(11, sh.getPengeluaranKas());
                    ps.setString(12, sh.getCatatanTutup());
                    ps.setInt(13, sh.isPerluKlarifikasi() ? 1 : 0);
                    ps.setInt(14, sh.isAktif() ? 1 : 0);
                    ps.executeUpdate();
                }
            }
            c.commit();
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menyimpan shift: " + e.getMessage(), e);
        }
    }

    private static Barang cariBarang(List<Barang> daftar, String kode) {
        for (Barang b : daftar) {
            if (b.getKodeBarang().equals(kode)) {
                return b;
            }
        }
        return null;
    }
}
