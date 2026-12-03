# e. Bukti GUI hanya memanggil objek (tanpa logika bisnis)

Tempel salah satu (atau kedua) gambar berikut ke kotak **e** pada LKPD:

- `e2-gui-bayar.png` — paling kuat: event handler tombol **Bayar & Cetak Struk**.
- `e1-gui-tambah-keranjang.png` — event handler tombol **Tambah ke Keranjang**.
- `e3-gui-kirim-antrean.png` — event handler tombol **Kirim Antrean**.

## Potongan kode (teks, jika perlu diketik ulang)

`src/com/sinarmart/pos/gui/KasirPanel.java`

```java
JButton btnBayar = new JButton("Bayar & Cetak Struk");
btnBayar.addActionListener(e -> prosesBayar());
```

Di dalam `prosesBayar()`, GUI hanya memanggil method objek:

```java
try {
    transaksiAktif.selesaikanTransaksi(pembayaran);   // logika pembayaran: Transaksi
    antrean.enqueue(transaksiAktif);                  // logika antrean: AntreanKirim
    daftarTransaksiLokal.add(transaksiAktif);
    shiftAktif.catatTransaksi(transaksiAktif);        // logika shift: Shift

    if (fileBarang != null) DatabaseLokal.simpanBarang(daftarBarang);
    if (fileTransaksi != null) DatabaseLokal.simpanTransaksi(daftarTransaksiLokal);

    Struk.cetakKeFile(transaksiAktif, folderStruk);   // logika struk: Struk
    syncService.sinkronisasiSekarang();               // logika sinkronisasi: service
    filterKatalog();

    Frame parent = (Frame) SwingUtilities.getWindowAncestor(this);
    StrukDialog dialog = new StrukDialog(parent, transaksiAktif, folderStruk);
    dialog.setVisible(true);                          // GUI hanya menampilkan hasil
}
```

`src/com/sinarmart/pos/gui/KasirPanel.java` — tombol tambah barang:

```java
btnTambah.addActionListener(e -> {
    int row = tabelKatalog.getSelectedRow();
    if (row == -1) {
        JOptionPane.showMessageDialog(this, "Pilih barang terlebih dahulu", ...);
        return;
    }
    int modelRow = tabelKatalog.convertRowIndexToModel(row);
    String kode = (String) modelKatalog.getValueAt(modelRow, 0);
    int qty = (Integer) spinQty.getValue();
    tambahKeKeranjang(kode, qty);                     // panggil method objek
});

private void tambahKeKeranjang(String kodeBarang, int qty) {
    ...
    try {
        transaksiAktif.tambahBarang(target, qty);     // logika stok: Transaksi + Barang
        perbaruiTabelKeranjang();                     // hanya tampilan
        perbaruiRingkasan();                          // hanya tampilan
    } catch (Exception ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), ...);
    }
}
```

## Mengapa ini membuktikan GUI tanpa logika bisnis

- Event handler hanya membaca widget (`getSelectedRow`, `getValueAt`, `getValue`) dan
  memanggil method objek.
- Validasi stok dan pengurangan stok dilakukan di
  `Transaksi.tambahBarang()` / `Transaksi.selesaikanTransaksi()` dan
  `Barang.getStok()` / `Barang.kurangiStok()`.
- Validasi nominal dan kembalian dilakukan di
  `PembayaranTunai.validasi()` / `PembayaranTunai.hitungKembalian()`.
  GUI hanya menampilkan pratinjau kembalian saat kasir mengetik nominal;
  angka final dan validasinya tetap berasal dari objek pembayaran.
- Pengiriman ulang dan idempotensi dilakukan di
  `SinkronisasiService`, `AntreanKirim`, dan `LayananServer`.
- GUI hanya memperbarui tabel/label dan menampilkan pesan error yang dilempar
  objek model.

## Narasi siap tempel

> Pada aplikasi Sinar Mart, event handler tombol hanya memanggil method objek
> logika bisnis. Tombol **Tambah ke Keranjang** memanggil
> `Transaksi.tambahBarang()`; pemeriksaan dan pengurangan stok dijalankan oleh
> `Transaksi` dan `Barang`. Tombol **Bayar & Cetak Struk** memanggil
> `Transaksi.selesaikanTransaksi()`, `AntreanKirim.enqueue()`,
> `Shift.catatTransaksi()`, `Struk.cetakKeFile()`, dan
> `SinkronisasiService.sinkronisasiSekarang()`. GUI hanya membaca input,
> memanggil method objek, lalu menampilkan hasil atau pesan error. Aturan
> bisnis seperti validasi stok, diskon, total, dan kembalian final berada di
> kelas model/service; GUI hanya menampilkan pratinjau kembalian saat nominal
> diketik.