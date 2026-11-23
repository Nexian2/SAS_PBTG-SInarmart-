# Aplikasi Kasir Toko Sinar Mart (POS)
**Ujian Sumatif Akhir Semester (SAS) Ganjil - Pemrograman Berbasis Teks dan Grafis (PBTG)**
Tingkat/Keahlian: XI Rekayasa Perangkat Lunak (RPL) - SMK Bina Informatika

---

## 1. Deskripsi Proyek
Aplikasi Point of Sale (POS) berbasis **Java Swing (GUI)** yang mengimplementasikan pemrograman berorientasi objek (OOP), validasi aturan bisnis transaksi, pencetakan struk, dan mekanisme sinkronisasi data *offline-to-online* dengan penanganan *idempotency key* (mencegah pencatatan transaksi ganda saat koneksi terputus dan dikirim ulang).

## 2. Struktur Proyek & Arsitektur Paket
```
SAS_PBTG_SinarMart/
├── src/com/sinarmart/pos/
│   ├── Main.java               # Titik masuk utama aplikasi (Entry point)
│   ├── model/                  # Entitas bisnis murni (OOP)
│   │   ├── Barang.java
│   │   ├── DetailTransaksi.java
│   │   ├── Transaksi.java
│   │   ├── Pembayaran.java     # Abstract class
│   │   ├── PembayaranTunai.java
│   │   ├── PembayaranNonTunai.java
│   │   └── Shift.java
│   ├── service/                # Logika bisnis, persistence, & sinkronisasi
│   │   ├── Struk.java          # Generator & printer struk TXT
│   │   ├── LayananServer.java  # Mock server pusat dengan deduplikasi Idempotency Key
│   │   ├── AntreanKirim.java   # Antrean transaksi lokal offline
│   │   ├── SinkronisasiService.java
│   │   └── PenyimpananLokal.java # File persistence (JSON)
│   └── gui/                    # Antarmuka Pengguna (Java Swing)
│       ├── MainFrame.java
│       ├── KasirPanel.java
│       ├── RiwayatPanel.java
│       ├── IndikatorKoneksiBar.java
│       ├── BukaShiftDialog.java
│       ├── TutupShiftDialog.java
│       └── StrukDialog.java
├── test/com/sinarmart/pos/test/ # Automated Unit Tests
├── data/                       # Penyimpanan lokal (barang, transaksi, struk)
├── build.sh                    # Script kompilasi & build JAR
├── run.sh                      # Script menjalankan aplikasi
└── test.sh                     # Script menjalankan unit test
```

## 3. Aturan Bisnis & Validasi
1. **Diskon 5%**: Diterapkan secara otomatis hanya jika total belanja **> Rp100.000** (tepat Rp100.000 tidak dikenakan diskon).
2. **Nomor Transaksi**: `TRX-YYYYMMDD-NNNN` digenerate berurutan secara otomatis.
3. **Idempotency Key**: Setiap transaksi memiliki kunci unik (UUID) sehingga pengiriman ulang saat jaringan pulih tidak menimbulkan transaksi ganda di server pusat.
4. **Validasi Tunai**: Pembayaran uang tunai yang kurang dari total belanja ditolak dengan pesan kesalahan jelas.
5. **Shift Tunggal**: Satu kasir hanya dapat membuka satu shift aktif dalam satu waktu.
6. **Immutability**: Transaksi yang sudah berstatus lunas tidak dapat diubah atau dihapus.

---
