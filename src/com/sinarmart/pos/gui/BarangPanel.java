package com.sinarmart.pos.gui;

import com.sinarmart.pos.model.Barang;
import com.sinarmart.pos.model.Peran;
import com.sinarmart.pos.service.DatabaseLokal;
import com.sinarmart.pos.service.Struk;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/**
 * Panel pengelolaan data barang (P1) untuk admin gudang dan pemilik.
 * Kode barang diperlakukan sebagai barcode unik. Admin gudang mencatat barang,
 * harga beli, dan stok awal; pemilik menetapkan harga jual dan stok minimum.
 */
public class BarangPanel extends JPanel {
    private final List<Barang> daftarBarang;
    private final Peran peran;
    private final Runnable onBerubah;

    private final DefaultTableModel modelTabel;
    private final JTable tabel;
    private final JTextField txtCari;
    private final JTextField txtKode;
    private final JTextField txtNama;
    private final JTextField txtKategori;
    private final JTextField txtSatuan;
    private final JTextField txtHargaBeli;
    private final JTextField txtHargaJual;
    private final JTextField txtStokMin;
    private final JSpinner spinStok;
    private final JSpinner spinTambahStok;
    private final JCheckBox chkAktif;
    private final JLabel lblMode;

    private boolean modeBaru = true;
    private Barang barangDiedit;

    public BarangPanel(List<Barang> daftarBarang) {
        this(daftarBarang, Peran.PEMILIK, null);
    }

    public BarangPanel(List<Barang> daftarBarang, Runnable onBerubah) {
        this(daftarBarang, Peran.PEMILIK, onBerubah);
    }

    public BarangPanel(List<Barang> daftarBarang, Peran peran, Runnable onBerubah) {
        this.daftarBarang = daftarBarang;
        this.peran = peran != null ? peran : Peran.PEMILIK;
        this.onBerubah = onBerubah;

        setLayout(new BorderLayout(14, 0));
        setBackground(Tema.BG);

        txtCari = new JTextField();
        Tema.gayaField(txtCari);
        txtKode = new JTextField();
        Tema.gayaField(txtKode);
        txtNama = new JTextField();
        Tema.gayaField(txtNama);
        txtKategori = new JTextField();
        Tema.gayaField(txtKategori);
        txtSatuan = new JTextField();
        Tema.gayaField(txtSatuan);
        txtHargaBeli = new JTextField();
        Tema.gayaField(txtHargaBeli);
        txtHargaJual = new JTextField();
        Tema.gayaField(txtHargaJual);
        txtStokMin = new JTextField();
        Tema.gayaField(txtStokMin);
        spinStok = new JSpinner(new SpinnerNumberModel(0, 0, 1_000_000, 1));
        spinStok.setFont(Tema.font(13f));
        spinStok.setAlignmentX(Component.LEFT_ALIGNMENT);
        spinStok.setMaximumSize(new Dimension(Integer.MAX_VALUE,
            spinStok.getPreferredSize().height));
        spinTambahStok = new JSpinner(new SpinnerNumberModel(1, 1, 1_000_000, 1));
        spinTambahStok.setFont(Tema.font(13f));
        spinTambahStok.setAlignmentX(Component.LEFT_ALIGNMENT);
        chkAktif = new JCheckBox("Aktif dijual", true);
        chkAktif.setOpaque(false);
        chkAktif.setFont(Tema.font(12.5f));
        lblMode = Tema.lembut("Mode: Barang Baru", 11f);

        modelTabel = new DefaultTableModel(new String[]{
            "Barcode", "Nama Barang", "Kategori", "Satuan", "Harga Beli", "Harga Jual",
            "Stok", "Stok Min", "Status"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tabel = new JTable(modelTabel);
        Tema.gayaTabel(tabel);
        tabel.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabel.getColumnModel().getColumn(1).setPreferredWidth(170);

        add(buatPanelTabel(), BorderLayout.CENTER);
        add(buatPanelForm(), BorderLayout.EAST);

        perbaruiTabel();
        kosongkanForm(true);
    }

    private JPanel buatPanelTabel() {
        Tema.PanelKartu pnl = Tema.kartu(new BorderLayout(0, 10));
        pnl.setBorder(new javax.swing.border.EmptyBorder(18, 20, 16, 20));

        JPanel kepala = Tema.transparan(new BorderLayout(10, 0));
        JPanel teks = Tema.transparan();
        teks.setLayout(new BoxLayout(teks, BoxLayout.Y_AXIS));
        teks.add(Tema.judul("Data Barang & Barcode", 15f));
        teks.add(Box.createVerticalStrut(3));
        teks.add(Tema.lembut("Barcode unik, harga, dan stok terkini. "
            + "Barang diskontinu dinonaktifkan, bukan dihapus.", 10.5f));
        kepala.add(teks, BorderLayout.WEST);

        JPanel pnlCari = Tema.transparan(new BorderLayout(6, 0));
        txtCari.setPreferredSize(new Dimension(210, 36));
        txtCari.setToolTipText("Cari barcode, nama, atau kategori");
        pnlCari.add(txtCari, BorderLayout.CENTER);
        JButton btnCari = Tema.tombolLembut("Cari");
        btnCari.addActionListener(e -> perbaruiTabel());
        pnlCari.add(btnCari, BorderLayout.EAST);
        kepala.add(pnlCari, BorderLayout.EAST);
        pnl.add(kepala, BorderLayout.NORTH);

        txtCari.addActionListener(e -> perbaruiTabel());
        pnl.add(Tema.gulir(tabel), BorderLayout.CENTER);

        JLabel info = Tema.lembut("Klik baris untuk mengubah. "
            + "Barcode ganda akan ditolak sistem.", 10.5f);
        pnl.add(info, BorderLayout.SOUTH);
        return pnl;
    }

    private JPanel buatPanelForm() {
        Tema.PanelKartu pnl = Tema.kartu(new BorderLayout(0, 12));
        pnl.setPreferredSize(new Dimension(360, 100));
        pnl.setBorder(new javax.swing.border.EmptyBorder(18, 20, 16, 20));

        JPanel kepala = Tema.transparan(new BorderLayout());
        kepala.add(Tema.judul("Form Barang", 15f), BorderLayout.WEST);
        kepala.add(lblMode, BorderLayout.EAST);
        pnl.add(kepala, BorderLayout.NORTH);

        JPanel isi = Tema.transparan();
        isi.setLayout(new BoxLayout(isi, BoxLayout.Y_AXIS));

        isi.add(label("Barcode"));
        isi.add(txtKode);
        isi.add(Box.createVerticalStrut(9));
        isi.add(label("Nama Barang"));
        isi.add(txtNama);
        isi.add(Box.createVerticalStrut(9));

        JPanel barisDua = Tema.transparan(new GridLayout(1, 2, 10, 0));
        JPanel kiri = Tema.transparan();
        kiri.setLayout(new BoxLayout(kiri, BoxLayout.Y_AXIS));
        kiri.add(label("Kategori"));
        kiri.add(txtKategori);
        JPanel kanan = Tema.transparan();
        kanan.setLayout(new BoxLayout(kanan, BoxLayout.Y_AXIS));
        kanan.add(label("Satuan"));
        kanan.add(txtSatuan);
        barisDua.add(kiri);
        barisDua.add(kanan);
        isi.add(barisDua);
        isi.add(Box.createVerticalStrut(9));

        JPanel barisHarga = Tema.transparan(new GridLayout(1, 2, 10, 0));
        JPanel kiriHarga = Tema.transparan();
        kiriHarga.setLayout(new BoxLayout(kiriHarga, BoxLayout.Y_AXIS));
        kiriHarga.add(label("Harga Beli (Rp)"));
        kiriHarga.add(txtHargaBeli);
        JPanel kananHarga = Tema.transparan();
        kananHarga.setLayout(new BoxLayout(kananHarga, BoxLayout.Y_AXIS));
        kananHarga.add(label("Harga Jual (Rp)"));
        kananHarga.add(txtHargaJual);
        barisHarga.add(kiriHarga);
        barisHarga.add(kananHarga);
        isi.add(barisHarga);
        isi.add(Box.createVerticalStrut(9));

        JPanel barisStok = Tema.transparan(new GridLayout(1, 2, 10, 0));
        JPanel kiriStok = Tema.transparan();
        kiriStok.setLayout(new BoxLayout(kiriStok, BoxLayout.Y_AXIS));
        kiriStok.add(label(modeBaru ? "Stok Awal" : "Stok Tercatat"));
        kiriStok.add(spinStok);
        JPanel kananStok = Tema.transparan();
        kananStok.setLayout(new BoxLayout(kananStok, BoxLayout.Y_AXIS));
        kananStok.add(label("Stok Minimum"));
        kananStok.add(txtStokMin);
        barisStok.add(kiriStok);
        barisStok.add(kananStok);
        isi.add(barisStok);
        isi.add(Box.createVerticalStrut(10));
        isi.add(chkAktif);

        if (peran == Peran.ADMIN_GUDANG) {
            txtHargaJual.setEnabled(false);
            txtStokMin.setEnabled(false);
            txtHargaJual.setToolTipText("Harga jual ditetapkan oleh pemilik");
            txtStokMin.setToolTipText("Batas stok minimum ditetapkan oleh pemilik");
            spinStok.setEnabled(true);
        }

        pnl.add(isi, BorderLayout.CENTER);

        JPanel aksi = Tema.transparan();
        aksi.setLayout(new BoxLayout(aksi, BoxLayout.Y_AXIS));

        JPanel barisTombol = Tema.transparan(new GridLayout(1, 2, 8, 0));
        JButton btnBaru = Tema.tombolGaris("Barang Baru");
        btnBaru.addActionListener(e -> kosongkanForm(true));
        JButton btnSimpan = Tema.tombolUtama("Simpan");
        btnSimpan.addActionListener(e -> simpan());
        barisTombol.add(btnBaru);
        barisTombol.add(btnSimpan);
        aksi.add(barisTombol);
        aksi.add(Box.createVerticalStrut(8));

        JButton btnAktif = Tema.tombolGaris("Aktif / Nonaktifkan");
        btnAktif.addActionListener(e -> ubahStatusAktif());
        aksi.add(btnAktif);
        aksi.add(Box.createVerticalStrut(10));

        JPanel pnlTambah = Tema.transparan(new BorderLayout(6, 0));
        pnlTambah.add(spinTambahStok, BorderLayout.CENTER);
        JButton btnTambahStok = Tema.tombolLembut("Tambah Stok");
        btnTambahStok.addActionListener(e -> tambahStok());
        pnlTambah.add(btnTambahStok, BorderLayout.EAST);
        aksi.add(pnlTambah);

        JLabel lblCatatan = Tema.lembut(peran == Peran.ADMIN_GUDANG
            ? "<html>Admin gudang mencatat barcode, harga beli, dan stok awal. "
              + "Harga jual serta stok minimum ditetapkan pemilik.</html>"
            : "<html>Harga jual tidak boleh lebih rendah dari harga beli. "
              + "Riwayat transaksi lama tetap memakai harga saat transaksi.</html>", 10f);
        lblCatatan.setBorder(new javax.swing.border.EmptyBorder(10, 0, 0, 0));
        aksi.add(lblCatatan);
        pnl.add(aksi, BorderLayout.SOUTH);

        tabel.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                isiFormDariBaris();
            }
        });
        return pnl;
    }

    private JLabel label(String teks) {
        JLabel l = Tema.lembut(teks, 10.5f);
        l.setFont(Tema.font(Font.BOLD, 10.5f));
        l.setBorder(new javax.swing.border.EmptyBorder(0, 0, 3, 0));
        return l;
    }

    public void perbaruiData() {
        perbaruiTabel();
        if (barangDiedit != null) {
            isiForm(barangDiedit);
        }
    }

    private void perbaruiTabel() {
        modelTabel.setRowCount(0);
        String kunci = txtCari.getText().trim().toLowerCase();
        for (Barang b : daftarBarang) {
            if (!kunci.isEmpty()
                && !b.getKodeBarang().toLowerCase().contains(kunci)
                && !b.getNamaBarang().toLowerCase().contains(kunci)
                && !(b.getKategori() != null && b.getKategori().toLowerCase().contains(kunci))) {
                continue;
            }
            modelTabel.addRow(new Object[]{
                b.getKodeBarang(),
                b.getNamaBarang(),
                b.getKategori(),
                b.getSatuan(),
                "Rp " + Struk.formatRupiah(b.getHargaBeli()),
                "Rp " + Struk.formatRupiah(b.getHargaJual()),
                b.getStok(),
                b.getStokMinimum(),
                b.isAktif() ? "Aktif" : "Nonaktif"
            });
        }
    }

    private Barang barangTerpilih() {
        int row = tabel.getSelectedRow();
        if (row == -1) {
            return null;
        }
        int modelRow = tabel.convertRowIndexToModel(row);
        String kode = (String) modelTabel.getValueAt(modelRow, 0);
        for (Barang b : daftarBarang) {
            if (b.getKodeBarang().equals(kode)) {
                return b;
            }
        }
        return null;
    }

    private void isiFormDariBaris() {
        Barang b = barangTerpilih();
        if (b == null) {
            return;
        }
        isiForm(b);
    }

    private void isiForm(Barang b) {
        modeBaru = false;
        barangDiedit = b;
        lblMode.setText("Mode: Ubah");
        txtKode.setText(b.getKodeBarang());
        txtKode.setEditable(false);
        txtKode.setBackground(UIManager.getColor("TextField.background"));
        txtNama.setText(b.getNamaBarang());
        txtKategori.setText(b.getKategori());
        txtSatuan.setText(b.getSatuan());
        txtHargaBeli.setText(String.valueOf((long) b.getHargaBeli()));
        txtHargaJual.setText(String.valueOf((long) b.getHargaJual()));
        spinStok.setValue(b.getStok());
        txtStokMin.setText(String.valueOf(b.getStokMinimum()));
        chkAktif.setSelected(b.isAktif());
    }

    private void kosongkanForm(boolean baru) {
        modeBaru = baru;
        barangDiedit = null;
        lblMode.setText(baru ? "Mode: Barang Baru" : "Mode: Ubah");
        tabel.clearSelection();
        txtKode.setText("");
        txtKode.setEditable(true);
        txtKode.setBackground(UIManager.getColor("TextField.background"));
        txtNama.setText("");
        txtKategori.setText("");
        txtSatuan.setText("");
        txtHargaBeli.setText("");
        txtHargaJual.setText("");
        spinStok.setValue(0);
        txtStokMin.setText(peran == Peran.PEMILIK ? "0" : "5");
        chkAktif.setSelected(true);
        spinTambahStok.setValue(1);
    }

    private void simpan() {
        try {
            boolean pemilik = peran == Peran.PEMILIK;
            String kode = txtKode.getText().trim();
            String nama = txtNama.getText().trim();
            if (kode.isEmpty() || nama.isEmpty()) {
                throw new IllegalArgumentException("Barcode dan nama barang wajib diisi");
            }
            if (txtKategori.getText().trim().isEmpty() || txtSatuan.getText().trim().isEmpty()) {
                throw new IllegalArgumentException("Kategori dan satuan wajib diisi");
            }
            double hargaBeli = bacaAngka(txtHargaBeli.getText(), "Harga beli");
            double hargaJual = pemilik
                ? bacaAngka(txtHargaJual.getText(), "Harga jual")
                : hargaBeli;
            int stok = (Integer) spinStok.getValue();
            int stokMin = pemilik
                ? (int) bacaAngka(txtStokMin.getText(), "Stok minimum")
                : 5;

            if (modeBaru) {
                for (Barang b : daftarBarang) {
                    if (b.getKodeBarang().equalsIgnoreCase(kode)) {
                        throw new IllegalArgumentException("Kode barcode sudah digunakan");
                    }
                }
                if (!pemilik) {
                    // Admin gudang mencatat harga beli dan stok awal. Harga jual
                    // sementara disamakan agar barang dapat langsung dipindai,
                    // lalu pemilik menetapkannya pada menu yang sama.
                    hargaJual = hargaBeli;
                    stokMin = 5;
                }
                Barang baru = new Barang(kode, nama, txtKategori.getText().trim(),
                    txtSatuan.getText().trim(), hargaBeli, hargaJual, stok, stokMin);
                baru.setAktif(chkAktif.isSelected());
                daftarBarang.add(baru);
            } else {
                Barang b = barangDiedit;
                if (b == null) {
                    throw new IllegalStateException("Pilih barang yang akan diubah");
                }
                b.perbaruiHarga(hargaBeli, pemilik ? hargaJual : b.getHargaJual());
                b.setNamaBarang(nama);
                b.setKategori(txtKategori.getText().trim());
                b.setSatuan(txtSatuan.getText().trim());
                b.sesuaikanStok(stok);
                if (pemilik) {
                    b.setStokMinimum(stokMin);
                }
                b.setAktif(chkAktif.isSelected());
            }

            DatabaseLokal.simpanBarang(daftarBarang);
            perbaruiTabel();
            if (onBerubah != null) onBerubah.run();
            JOptionPane.showMessageDialog(this, "Data barang berhasil disimpan",
                "Berhasil", JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                "Data Barang Ditolak", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void ubahStatusAktif() {
        Barang b = barangDiedit != null ? barangDiedit : barangTerpilih();
        if (b == null) {
            JOptionPane.showMessageDialog(this, "Pilih barang terlebih dahulu",
                "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            b.setAktif(!b.isAktif());
            DatabaseLokal.simpanBarang(daftarBarang);
            perbaruiTabel();
            isiForm(b);
            if (onBerubah != null) onBerubah.run();
            JOptionPane.showMessageDialog(this,
                "Status barang diubah menjadi " + (b.isAktif() ? "Aktif" : "Nonaktif"),
                "Informasi", JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                "Gagal Mengubah Status", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void tambahStok() {
        Barang b = barangDiedit != null ? barangDiedit : barangTerpilih();
        if (b == null) {
            JOptionPane.showMessageDialog(this, "Pilih barang terlebih dahulu",
                "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            int qty = (Integer) spinTambahStok.getValue();
            b.tambahStok(qty);
            DatabaseLokal.simpanBarang(daftarBarang);
            perbaruiTabel();
            isiForm(b);
            if (onBerubah != null) onBerubah.run();
            JOptionPane.showMessageDialog(this, "Stok " + b.getNamaBarang()
                + " bertambah " + qty + " menjadi " + b.getStok(),
                "Barang Masuk", JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                "Gagal Menambah Stok", JOptionPane.ERROR_MESSAGE);
        }
    }

    private double bacaAngka(String teks, String label) {
        try {
            String bersih = teks.trim().replace(".", "").replace(",", ".");
            double nilai = Double.parseDouble(bersih);
            if (nilai < 0) {
                throw new NumberFormatException();
            }
            return nilai;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(label + " harus berupa angka tidak negatif");
        }
    }
}