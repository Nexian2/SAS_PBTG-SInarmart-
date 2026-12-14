<div align="center">
  <img src="sinar-mart.png" alt="Sinar Mart Logo" width="220">

  <h1>Aplikasi Kasir Toko Sinar Mart</h1>
  <p>Proyek SAS Mata Pelajaran Pemrograman Berbasis Teks dan Grafis (PBTG) — Kelas XI RPL.</p>

  <p>
    <img src="https://cdn.jsdelivr.net/gh/devicons/devicon@latest/icons/java/java-original.svg" alt="Java" width="64" height="64">
  </p>
  <p>
    <img src="https://img.shields.io/badge/Java-21-orange?logo=openjdk&logoColor=white" alt="Java 21">
    <img src="https://img.shields.io/badge/Database-MySQL-4479A1?logo=mysql&logoColor=white" alt="MySQL">
    <img src="https://img.shields.io/badge/Interface-Java%20Swing-orange" alt="Java Swing">
  </p>
</div>

---

## Struktur Folder
```
SAS_PBTG_SinarMart/
├── src/com/sinarmart/pos/
│   ├── Main.java
│   ├── model/
│   │   ├── Barang.java
│   │   ├── DetailTransaksi.java
│   │   ├── Transaksi.java
│   │   ├── Pembayaran.java
│   │   ├── PembayaranTunai.java
│   │   ├── PembayaranNonTunai.java
│   │   ├── Pengguna.java
│   │   ├── Peran.java
│   │   ├── Shift.java
│   │   ├── Pemasok.java
│   │   ├── DetailPesanan.java
│   │   ├── PesananPembelian.java
│   │   ├── Retur.java
│   │   └── DetailRetur.java
│   ├── service/
│   │   ├── Struk.java
│   │   ├── AuthService.java
│   │   ├── LayananServer.java
│   │   ├── AntreanKirim.java
│   │   ├── SinkronisasiService.java
│   │   ├── PenyimpananLokal.java
│   │   ├── PengadaanService.java
│   │   ├── ReturService.java
│   │   └── DatabaseLokal.java
│   └── gui/
│       ├── MainFrame.java
│       ├── LoginDialog.java
│       ├── KasirPanel.java
│       ├── RiwayatPanel.java
│       ├── BarangPanel.java
│       ├── PengadaanPanel.java
│       ├── PemasokDialog.java
│       ├── TerimaPesananDialog.java
│       ├── ReturPanel.java
│       ├── ReturDialog.java
│       ├── LaporanPanel.java
│       ├── IndikatorKoneksiBar.java
│       ├── BukaShiftDialog.java
│       ├── TutupShiftDialog.java
│       ├── PemasokPanel.java
│       ├── Tema.java
│       └── StrukDialog.java
├── lib/
│   └── mysql-connector-j-26.7.0.jar
├── data/
│   ├── barang.json
│   └── struk/
├── db.properties.example
```

## Database
Aplikasi memakai **MySQL** (JDBC MySQL Connector/J), khas server **XAMPP/LAMP**.
Konfigurasi ada di `db.properties` (opsional). Kalau tidak ada, dipakai default:
`host=localhost`, `port=3306`, `user=root`, `password=(kosong)`, `database=sinarmart`.
Database dan tabel (`barang`, `transaksi`, `detail_transaksi`, `shift`, `pengguna`,
`pemasok`, `pesanan_pembelian`, `detail_pesanan`, `retur`, `detail_retur`) dibuat otomatis.
Saat pertama dijalankan, tabel `barang` diisi dari `data/barang.json`, sedangkan
tabel `pengguna` diisi akun bawaan untuk kasir, admin gudang, dan pemilik.

Kalau MySQL kamu pakai password, salin lalu edit konfigurasi:
```bash
cp db.properties.example db.properties
# lalu isi password di db.properties
```

Nyalakan MySQL XAMPP:
```bash
sudo /opt/lampp/lampp startmysql
```

Cek isi database (opsional):
```bash
mysql -u root -e "USE sinarmart; SHOW TABLES;"
mysql -u root -e "USE sinarmart; SELECT id_transaksi, status_kirim, total_akhir FROM transaksi;"
mysql -u root -e "USE sinarmart; SELECT username, nama, peran FROM pengguna;"
mysql -u root -e "USE sinarmart; SELECT id_pesanan, nama_pemasok, status, metode_pembayaran, dibayar FROM pesanan_pembelian;"
mysql -u root -e "USE sinarmart; SELECT id_retur, id_transaksi, status, total_kembali, kerugian FROM retur;"
```

## Cara Menjalankan

### 1. Compile
Dari folder root proyek, jalankan:
```bash
mkdir -p bin
javac --release 21 -encoding UTF-8 -cp lib/mysql-connector-j-26.7.0.jar -d bin $(find src -name "*.java")
```

### 2. Jalankan Aplikasi
```bash
java -cp bin:lib/mysql-connector-j-26.7.0.jar com.sinarmart.pos.Main
```
> Pastikan MySQL XAMPP sudah menyala, dan jalankan dari folder root proyek supaya `data/` & `db.properties` ditemukan.

### Login, Aktor, dan Logout

Saat aplikasi dijalankan, muncul dialog **Login Pengguna**. Akun tersimpan di
tabel `pengguna` pada database MySQL, bukan di kode program. Akun bawaan:

| Username | Password | Peran |
|----------|----------|-------|
| `kasir1` | `kasir123` | Kasir |
| `gudang1` | `gudang123` | Admin Gudang |
| `owner` | `owner123` | Pemilik |
| `pemasok1` | `pemasok123` | Pemasok (PMK-001 CV Sumber Rezeki) |
| `pemasok2` | `pemasok123` | Pemasok (PMK-002 PT Duta Sembako) |

Kata sandi disimpan sebagai hash **SHA-256**. Akun bawaan hanya dibuat jika
username tersebut belum ada, sehingga perubahan password di database tidak
tertimpa saat aplikasi dijalankan ulang.

Hak akses menu berdasarkan peran:

| Peran | Menu yang tersedia |
|-------|--------------------|
| Kasir | Kasir Penjualan, Riwayat Transaksi, Retur Barang, Buka/Tutup Shift |
| Admin Gudang | Kelola Barang (tambah barang, harga beli, stok), Pengadaan (pemasok, pesanan, penerimaan) |
| Pemilik | Kasir Penjualan, Riwayat Transaksi, Retur Barang, Kelola Barang, Pengadaan, Laporan, Buka/Tutup Shift |
| Pemasok | Pesanan Pemasok (hanya PO miliknya sendiri, status penerimaan, verifikasi kerusakan, serta status utang/lunas dan jatuh tempo) |

Sesuai P1, admin gudang mengisi data barang dan **harga beli**; kolom **harga
jual** dan **stok minimum** hanya dapat diubah oleh pemilik. Barang baru dari
admin memakai harga jual sementara sama dengan harga beli sampai pemilik
menetapkannya, dan barang tidak dijual lagi dinonaktifkan (bukan dihapus).

Setiap pengguna dapat menekan tombol **Logout** di kanan atas. Jika masih ada
shift aktif, aplikasi menawarkan untuk menutup shift terlebih dahulu; setelah
logout, dialog login muncul kembali tanpa mematikan aplikasi. Jika login
dibatalkan, aplikasi ditutup.

Nama kasir pada dialog **Buka Shift** otomatis mengikuti akun yang login dan
tidak dapat diubah, sehingga shift selalu tercatat atas nama kasir yang benar.

### Alur Pengadaan (P2)

1. Login sebagai **admin** (atau **pemilik**), buka tab **Pengadaan**.
2. Sub-tab **Stok Menipis** menampilkan barang aktif yang stoknya di bawah batas
   minimum. Admin dapat menekan **Kelola Pemasok...** untuk menambah/mengubah
   pemasok, lalu memilih pemasok pada daftar.
3. Klik **Buat Pesanan dari Stok Menipis**; aplikasi membuat pesanan berstatus
   `DIPESAN` dan menyimpannya ke database.
4. Saat barang datang, pilih pesanan pada sub-tab **Pesanan Pembelian** lalu klik
   **Terima Barang**. Isi jumlah fisik yang diterima (boleh sebagian), pilih
   pembayaran **TUNAI** atau **UTANG**, dan isi tanggal jatuh tempo untuk utang.
5. Stok bertambah sesuai jumlah diterima. Utang dapat ditandai lunas dengan
   tombol **Bayar Utang**; pesanan yang terlambat diberi tanda **(Terlambat)**.

### Alur Pemasok

1. Login sebagai **pemasok** (misalnya `pemasok1`/`pemasok123`).
2. Tab **Pesanan Pemasok** hanya menampilkan PO yang ditujukan kepada pemasok
   tersebut. Pemasok lain tidak dapat melihat data ini.
3. Pilih PO lalu klik **Lihat Detail Pesanan** untuk melihat jumlah faktur,
   barang diterima, barang rusak beserta status verifikasinya, metode
   pembayaran, jatuh tempo, dan status lunas/utang.
4. Menu kasir, master barang, pengadaan admin, dan laporan keuangan tidak
   tersedia; percobaan membukanya menampilkan pesan **Akses Ditolak**.

### Alur Retur (P5)

1. Login sebagai **kasir** (atau **pemilik**), buka tab **Retur Barang**.
2. Pilih transaksi lunas yang masih berumur maksimal **2 hari**, lalu klik
   **Ajukan Retur**.
3. Isi jumlah barang yang diretur dan kondisinya: **BAIK** (kembali ke stok)
   atau **RUSAK** (dicatat sebagai kerugian sebesar harga beli).
4. Retur tersimpan berstatus `DIAJUKAN`. Pemilik membuka tab yang sama, memilih
   retur, lalu menekan **Setujui** atau **Tolak**.
5. Setelah disetujui, barang kondisi baik menambah stok, sedangkan kerugian dan
   total uang kembali tampil pada daftar retur dan ringkasan **Laporan**.

## Hasil Pengujian

### Unit Test Otomatis (20 kasus, 20 lolos, dijalankan saat pengembangan)

| No | Kelas Test | Skenario | Hasil |
|----|-----------|----------|-------|
| 1 | BarangTest | Harga jual tidak boleh lebih rendah dari harga beli | PASS |
| 2 | BarangTest | Pengurangan stok berhasil jika stok cukup | PASS |
| 3 | BarangTest | Pengurangan stok gagal jika stok tidak cukup | PASS |
| 4 | BarangTest | Peringatan stok minimum | PASS |
| 5 | DiskonTest | Belanja di bawah Rp100.000 tidak dapat diskon | PASS |
| 6 | DiskonTest | Belanja tepat Rp100.000 tidak dapat diskon | PASS |
| 7 | DiskonTest | Belanja di atas Rp100.000 (Rp119.000) diskon 5% (Rp5.950) | PASS |
| 8 | TransaksiTest | Setiap transaksi memiliki idempotency key unik | PASS |
| 9 | TransaksiTest | Stok berkurang setelah transaksi lunas | PASS |
| 10 | TransaksiTest | Transaksi lunas tidak dapat diubah/dihapus (aturan 6) | PASS |
| 11 | PembayaranTest | Tunai nominal pas, kembalian 0 | PASS |
| 12 | PembayaranTest | Tunai nominal kurang ditolak (aturan 4) | PASS |
| 13 | PembayaranTest | Kalkulasi kembalian tunai (total Rp113.050, tunai Rp120.000) | PASS |
| 14 | PembayaranTest | Pembayaran non-tunai, kembalian selalu 0 | PASS |
| 15 | ShiftTest | Perhitungan selisih kas fisik laci kasir | PASS |
| 16 | ShiftTest | Transaksi ditolak jika shift sudah ditutup | PASS |
| 17 | ShiftTest | Shift kedua oleh kasir yang sama ditolak (aturan 9) | PASS |
| 18 | ShiftTest | Kasir lain diizinkan; setelah ditutup, kasir sama boleh buka lagi | PASS |
| 19 | SinkronisasiIdempotentTest | Simulasi offline: transaksi lunas masuk antrean kirim | PASS |
| 20 | SinkronisasiIdempotentTest | Kirim ulang tidak menduplikasi transaksi di server | PASS |

### Uji Skenario Manual

| No | Skenario | Langkah | Ekspektasi | Hasil |
|----|----------|---------|------------|-------|
| 1 | Transaksi normal (online) | Buka shift → pilih barang → bayar tunai | Struk tercetak 1x, status **Terkirim** | Sesuai |
| 2 | Koneksi putus (offline) | Klik **Ganti Mode (Online)** sampai berubah **(Offline)** → bayar transaksi | Transaksi tersimpan di database MySQL, masuk antrean, status **Menunggu kirim**, struk tetap tercetak | Sesuai |
| 3 | Kirim ulang setelah online | Klik **Ganti Mode (Offline)** sampai berubah **(Online)** / tombol **Sinkronkan Antrean** | Antrean terkirim, status berubah **Terkirim** | Sesuai |
| 4 | Kirim ulang berulang (Bukti 1–2) | Kirim antrean yang sama lebih dari sekali | Jumlah transaksi server tidak bertambah (idempotency key) | Sesuai |
| 5 | Stok tidak cukup | Pilih barang dengan qty melebihi stok | Pesan "Stok tidak mencukupi", transaksi ditolak | Sesuai |
| 6 | Tunai kurang | Bayar dengan nominal < total | Pesan "uang kurang dari total", transaksi ditolak | Sesuai |
| 7 | Ulang transaksi lunas | Ubah/hapus item transaksi yang sudah lunas | Pesan "Transaksi yang sudah lunas tidak boleh diubah" | Sesuai |
| 8 | Shift kedua kasir sama | Buka shift dengan nama kasir yang masih punya shift aktif | Pesan "sudah memiliki shift aktif", ditolak | Sesuai |
| 9 | Tutup shift | Masukkan uang fisik → Tutup Shift | Selisih dihitung, shift terkunci, transaksi baru ditolak | Sesuai |
| 10 | Diskon | Belanja tepat Rp100.000 vs di atas Rp100.000 | Tepat 100.000: tanpa diskon; di atas: diskon 5% | Sesuai |
| 11 | Login sesuai peran | Login `rina`, `admin`, `pemilik` | Nama dan peran tampil; menu sesuai hak akses | Sesuai |
| 12 | Logout | Klik **Logout** → konfirmasi | Kembali ke dialog login tanpa mematikan aplikasi | Sesuai |
| 13 | Shift saat logout | Logout ketika shift masih aktif | Ditawari tutup shift; shift yang ditinggal tetap tersimpan | Sesuai |
| 14 | Hak akses admin gudang | Login `admin` | Tab **Kelola Barang** dan **Pengadaan**, tanpa menu kasir/laporan | Sesuai |
| 15 | Hak akses pemilik | Login `pemilik` | Tab kasir, riwayat, retur, kelola barang, pengadaan, dan laporan tersedia | Sesuai |
| 16 | Hak akses kasir | Login `rina` | Tab kasir, riwayat, dan retur; tanpa kelola barang/pengadaan/laporan | Sesuai |
| 17 | Batas harga admin gudang | Login `admin` → buka Kelola Barang | Harga jual dan stok minimum tidak dapat diedit admin | Sesuai |
| 18 | Pesanan stok menipis (P2) | Admin → Pengadaan → pilih pemasok → **Buat Pesanan dari Stok Menipis** | Pesanan `DIPESAN` dibuat hanya untuk barang di bawah stok minimum | Sesuai |
| 19 | Terima barang dan utang (P2) | Pilih pesanan → **Terima Barang** → isi jumlah → pembayaran UTANG + jatuh tempo | Stok bertambah sesuai jumlah diterima; status utang dan jatuh tempo tersimpan | Sesuai |
| 20 | Bayar utang (P2) | Pilih pesanan utang → **Bayar Utang** | Status berubah lunas dan tersimpan di database | Sesuai |
| 21 | Retur dalam 2 hari (P5) | Kasir → Retur Barang → pilih transaksi → ajukan barang BAIK dan RUSAK → pemilik menyetujui | Barang baik menambah stok; barang rusak dicatat sebagai kerugian | Sesuai |
| 22 | Retur lewat 2 hari | Ajukan retur untuk transaksi berumur lebih dari 2 hari | Pesan penolakan "paling lambat 2 hari setelah pembelian" | Sesuai |
| 23 | Retur melebihi jumlah beli | Isi jumlah retur melebihi sisa barang yang belum diretur | Retur ditolak dengan pesan sisa yang dapat diretur | Sesuai |
| 24 | Laporan dengan retur (P6) | Setujui retur → buka tab Laporan | Ringkasan menampilkan total retur dan kerugian; laba kotor disesuaikan | Sesuai |

> **Bukti tangkapan layar** untuk skenario manual di atas tinggal kamu lampirkan sesuai kebutuhan laporan (mis. folder `bukti/`).
