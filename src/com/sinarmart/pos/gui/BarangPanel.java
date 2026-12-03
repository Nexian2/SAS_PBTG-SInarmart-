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
 * Panel admin gudang / pemilik untuk mengelola data barang:
 * menambah barang, memperbarui harga, menambah stok, dan menonaktifkan barang.
 * Panel ini hanya memanggil method objek Barang dan DatabaseLokal.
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

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        txtCari = new JTextField();
        txtKode = new JTextField();
        txtNama = new JTextField();
        txtKategori = new JTextField();
        txtSatuan = new JTextField();
        txtHargaBeli = new JTextField();
        txtHargaJual = new JTextField();
        txtStokMin = new JTextField();
        spinStok = new JSpinner(new SpinnerNumberModel(0, 0, 1_000_000, 1));
        spinTambahStok = new JSpinner(new SpinnerNumberModel(1, 1, 1_000_000, 1));
        chkAktif = new JCheckBox("Aktif dijual", true);

        modelTabel = new DefaultTableModel(new String[]{
            "Kode", "Nama", "Kategori", "Satuan", "Harga Beli", "Harga Jual",
            "Stok", "Stok Min", "Status"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tabel = new JTable(modelTabel);
        tabel.setRowHeight(24);
        tabel.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
            buatPanelTabel(), buatPanelForm());
        split.setResizeWeight(0.62);
        add(split, BorderLayout.CENTER);

        perbaruiTabel();
        kosongkanForm(true);
    }

    private JPanel buatPanelTabel() {
        JPanel pnl = new JPanel(new BorderLayout(8, 8));
        pnl.setBorder(BorderFactory.createTitledBorder("Data Barang"));

        JPanel pnlCari = new JPanel(new BorderLayout(5, 0));
        pnlCari.add(new JLabel("Cari: "), BorderLayout.WEST);
        pnlCari.add(txtCari, BorderLayout.CENTER);
        pnlCari.add(new JButton("Cari"), BorderLayout.EAST);
        txtCari.addActionListener(e -> perbaruiTabel());
        pnl.add(pnlCari, BorderLayout.NORTH);

        pnl.add(new JScrollPane(tabel), BorderLayout.CENTER);

        JLabel lblInfo = new JLabel("Klik baris untuk mengubah data. "
            + "Barang tidak dijual lagi dinonaktifkan, bukan dihapus.");
        lblInfo.setForeground(new Color(120, 130, 140));
        pnl.add(lblInfo, BorderLayout.SOUTH);
        return pnl;
    }

    private JPanel buatPanelForm() {
        JPanel pnl = new JPanel(new BorderLayout(8, 8));
        pnl.setBorder(BorderFactory.createTitledBorder("Form Barang"));

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Kode Barang:"));
        form.add(txtKode);
        form.add(new JLabel("Nama Barang:"));
        form.add(txtNama);
        form.add(new JLabel("Kategori:"));
        form.add(txtKategori);
        form.add(new JLabel("Satuan:"));
        form.add(txtSatuan);
        form.add(new JLabel("Harga Beli (Rp):"));
        form.add(txtHargaBeli);
        form.add(new JLabel("Harga Jual (Rp):"));
        form.add(txtHargaJual);
        form.add(new JLabel("Stok:"));
        form.add(spinStok);
        form.add(new JLabel("Stok Minimum:"));
        form.add(txtStokMin);
        form.add(new JLabel("Status:"));
        form.add(chkAktif);

        if (peran == Peran.ADMIN_GUDANG) {
            txtHargaJual.setEnabled(false);
            txtStokMin.setEnabled(false);
            txtHargaJual.setToolTipText("Harga jual ditetapkan oleh pemilik");
            txtStokMin.setToolTipText("Batas stok minimum ditetapkan oleh pemilik");
        }
        pnl.add(form, BorderLayout.NORTH);

        JPanel aksi = new JPanel(new GridLayout(0, 1, 8, 8));
        JButton btnBaru = new JButton("Barang Baru");
        btnBaru.addActionListener(e -> kosongkanForm(true));

        JButton btnSimpan = new JButton("Simpan");
        btnSimpan.addActionListener(e -> simpan());

        JButton btnAktif = new JButton("Aktif / Nonaktifkan");
        btnAktif.addActionListener(e -> ubahStatusAktif());

        JPanel pnlTambah = new JPanel(new BorderLayout(6, 0));
        pnlTambah.add(new JLabel("Tambah stok:"), BorderLayout.WEST);
        pnlTambah.add(spinTambahStok, BorderLayout.CENTER);
        JButton btnTambahStok = new JButton("Tambah");
        btnTambahStok.addActionListener(e -> tambahStok());
        pnlTambah.add(btnTambahStok, BorderLayout.EAST);

        aksi.add(btnBaru);
        aksi.add(btnSimpan);
        aksi.add(btnAktif);
        aksi.add(pnlTambah);

        JLabel lblCatatan = new JLabel(peran == Peran.ADMIN_GUDANG
            ? "<html>Admin gudang mencatat barang dan harga beli; harga jual serta "
              + "stok minimum ditetapkan pemilik.</html>"
            : "<html>Harga lama tetap tercatat pada transaksi yang sudah terjadi "
              + "karena detail transaksi menyimpan harga satuan.</html>");
        lblCatatan.setForeground(new Color(120, 130, 140));
        aksi.add(lblCatatan);
        pnl.add(aksi, BorderLayout.CENTER);

        tabel.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                isiFormDariBaris();
            }
        });
        return pnl;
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
        String kode = (String) modelTabel.getValueAt(row, 0);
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
        txtKode.setText(b.getKodeBarang());
        txtKode.setEditable(false);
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
        tabel.clearSelection();
        txtKode.setText("");
        txtKode.setEditable(true);
        txtNama.setText("");
        txtKategori.setText("");
        txtSatuan.setText("");
        txtHargaBeli.setText("");
        txtHargaJual.setText("");
        spinStok.setValue(0);
        txtStokMin.setText(peran == Peran.ADMIN_GUDANG ? "5" : "0");
        chkAktif.setSelected(true);
        spinTambahStok.setValue(1);
    }

    private void simpan() {
        try {
            boolean pemilik = peran == Peran.PEMILIK;
            String kode = txtKode.getText().trim();
            String nama = txtNama.getText().trim();
            if (kode.isEmpty() || nama.isEmpty()) {
                throw new IllegalArgumentException("Kode dan nama barang wajib diisi");
            }
            if (txtKategori.getText().trim().isEmpty() || txtSatuan.getText().trim().isEmpty()) {
                throw new IllegalArgumentException("Kategori dan satuan wajib diisi");
            }
            double hargaBeli = bacaAngka(txtHargaBeli.getText(), "Harga beli");
            double hargaJual = pemilik ? bacaAngka(txtHargaJual.getText(), "Harga jual") : 0;
            int stok = (Integer) spinStok.getValue();
            int stokMin = pemilik ? (int) bacaAngka(txtStokMin.getText(), "Stok minimum") : 5;

            if (modeBaru) {
                for (Barang b : daftarBarang) {
                    if (b.getKodeBarang().equalsIgnoreCase(kode)) {
                        throw new IllegalArgumentException("Kode barang sudah dipakai");
                    }
                }
                if (!pemilik) {
                    // Admin gudang hanya mencatat harga beli; harga jual awal
                    // disamakan dulu, lalu pemilik menetapkannya.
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