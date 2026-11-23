# Aplikasi Kasir Toko Sinar Mart
Proyek SAS Mata Pelajaran Pemrograman Berbasis Teks dan Grafis (PBTG) - Kelas XI RPL.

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
│   │   └── Shift.java
│   ├── service/
│   │   ├── Struk.java
│   │   ├── LayananServer.java
│   │   ├── AntreanKirim.java
│   │   ├── SinkronisasiService.java
│   │   └── PenyimpananLokal.java
│   └── gui/
│       ├── MainFrame.java
│       ├── KasirPanel.java
│       ├── RiwayatPanel.java
│       ├── IndikatorKoneksiBar.java
│       ├── BukaShiftDialog.java
│       ├── TutupShiftDialog.java
│       └── StrukDialog.java
├── test/com/sinarmart/pos/test/
│   ├── TestRunner.java
│   ├── BarangTest.java
│   ├── DiskonTest.java
│   ├── TransaksiTest.java
│   ├── PembayaranTest.java
│   ├── ShiftTest.java
│   └── SinkronisasiIdempotentTest.java
├── data/
│   ├── barang.json
│   └── struk/
├── build.sh
├── run.sh
└── test.sh
```

## Cara Menjalankan
1. Compile dan Build JAR:
   ```bash
   ./build.sh
   ```
2. Jalankan Program:
   ```bash
   ./run.sh
   ```
3. Jalankan Unit Test:
   ```bash
   ./test.sh
   ```
