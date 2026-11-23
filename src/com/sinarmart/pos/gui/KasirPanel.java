package com.sinarmart.pos.gui;

import com.sinarmart.pos.model.*;
import com.sinarmart.pos.service.*;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.util.List;
import java.util.function.Consumer;

/**
 * Panel Utama Kasir (Point of Sale).
 * Mengatur katalog produk, keranjang belanja, kalkulasi diskon 5%, dan pembayaran.
 */
public class KasirPanel extends JPanel {
    private final List<Barang> daftarBarang;
    private final List<Transaksi> daftarTransaksiLokal;
    private final AntreanKirim antrean;
    private final SinkronisasiService syncService;
    private final File fileBarang;
    private final File fileTransaksi;
    private final String folderStruk;
    private final Consumer<Transaksi> onTransaksiSelesai;

    private Shift shiftAktif;
    private Transaksi transaksiAktif;
    private int counterTrxHariIni;

    // Komponen GUI Katalog
    private JTextField txtCari;
    private JTable tabelKatalog;
    private DefaultTableModel modelKatalog;

    // Komponen GUI Keranjang
    private JTable tabelKeranjang;
    private DefaultTableModel modelKeranjang;

    // Komponen Ringkasan
    private JLabel lblNoTrx;
    private JLabel lblSubtotal;
    private JLabel lblDiskon;
    private JLabel lblTotalAkhir;

    // Komponen Pembayaran
    private JComboBox<String> cmbMetode;
    private JTextField txtNominalBayar;
    private JLabel lblKembalian;
    private JButton btnBayar;

    public KasirPanel(List<Barang> daftarBarang, List<Transaksi> daftarTransaksiLokal,
                      AntreanKirim antrean, SinkronisasiService syncService,
                      File fileBarang, File fileTransaksi, String folderStruk,
                      Consumer<Transaksi> onTransaksiSelesai) {
        this.daftarBarang = daftarBarang;
        this.daftarTransaksiLokal = daftarTransaksiLokal;
        this.antrean = antrean;
        this.syncService = syncService;
        this.fileBarang = fileBarang;
        this.fileTransaksi = fileTransaksi;
        this.folderStruk = folderStruk;
        this.onTransaksiSelesai = onTransaksiSelesai;
        this.counterTrxHariIni = daftarTransaksiLokal.size() + 1;

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, buatPanelKatalog(), buatPanelKeranjangDanBayar());
        splitPane.setResizeWeight(0.45);
        add(splitPane, BorderLayout.CENTER);
    }

    public void setShiftAktif(Shift shift) {
        this.shiftAktif = shift;
        mulaiTransaksiBaru();
    }

    private void mulaiTransaksiBaru() {
        if (shiftAktif == null || !shiftAktif.isAktif()) {
            transaksiAktif = null;
            if (lblNoTrx != null) lblNoTrx.setText("Shift Kasir Belum Terbuka");
            return;
        }

        // Format nomor transaksi: TRX-YYYYMMDD-NNNN
        String tgl = java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.BASIC_ISO_DATE);
        String noTrx = String.format("TRX-%s-%04d", tgl, counterTrxHariIni);
        transaksiAktif = new Transaksi(noTrx, shiftAktif.getNamaKasir());

        if (lblNoTrx != null) lblNoTrx.setText("No Transaksi: " + noTrx);
        if (modelKeranjang != null) modelKeranjang.setRowCount(0);
        if (txtNominalBayar != null) txtNominalBayar.setText("");
        perbaruiRingkasan();
    }

    private JPanel buatPanelKatalog() {
        JPanel pnl = new JPanel(new BorderLayout(8, 8));
        pnl.setBorder(BorderFactory.createTitledBorder("Katalog Produk Toko Sinar Mart"));

        // Kotak pencarian
        JPanel pnlCari = new JPanel(new BorderLayout(5, 0));
        pnlCari.add(new JLabel("Cari Barang: "), BorderLayout.WEST);
        txtCari = new JTextField();
        txtCari.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filterKatalog(); }
            @Override public void removeUpdate(DocumentEvent e) { filterKatalog(); }
            @Override public void changedUpdate(DocumentEvent e) { filterKatalog(); }
        });
        pnlCari.add(txtCari, BorderLayout.CENTER);
        pnl.add(pnlCari, BorderLayout.NORTH);

        // Tabel Katalog
        String[] cols = {"Kode", "Nama Barang", "Harga Jual", "Stok", "Satuan"};
        modelKatalog = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tabelKatalog = new JTable(modelKatalog);
        tabelKatalog.setRowHeight(24);
        tabelKatalog.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JScrollPane scroll = new JScrollPane(tabelKatalog);
        pnl.add(scroll, BorderLayout.CENTER);

        // Tombol Tambah ke Keranjang
        JPanel pnlBawah = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JLabel lblQty = new JLabel("Jumlah: ");
        JSpinner spinQty = new JSpinner(new SpinnerNumberModel(1, 1, 999, 1));
        JButton btnTambah = new JButton("+ Tambah ke Keranjang");
        btnTambah.setBackground(new Color(60, 179, 113));
        btnTambah.setForeground(Color.WHITE);
        btnTambah.setFont(new Font("SansSerif", Font.BOLD, 12));
        btnTambah.addActionListener(e -> {
            int row = tabelKatalog.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(this, "Pilih barang pada katalog terlebih dahulu!", "Peringatan", JOptionPane.WARNING_MESSAGE);
                return;
            }
            int modelRow = tabelKatalog.convertRowIndexToModel(row);
            String kode = (String) modelKatalog.getValueAt(modelRow, 0);
            int qty = (Integer) spinQty.getValue();
            tambahKeKeranjang(kode, qty);
        });

        pnlBawah.add(lblQty);
        pnlBawah.add(spinQty);
        pnlBawah.add(btnTambah);
        pnl.add(pnlBawah, BorderLayout.SOUTH);

        filterKatalog();
        return pnl;
    }

    private JPanel buatPanelKeranjangDanBayar() {
        JPanel pnl = new JPanel(new BorderLayout(8, 8));
        pnl.setBorder(BorderFactory.createTitledBorder("Keranjang Belanja & Pembayaran"));

        // Header info No TRX
        JPanel pnlTop = new JPanel(new BorderLayout());
        lblNoTrx = new JLabel("No Transaksi: -");
        lblNoTrx.setFont(new Font("SansSerif", Font.BOLD, 14));
        lblNoTrx.setForeground(new Color(25, 25, 112));
        pnlTop.add(lblNoTrx, BorderLayout.WEST);

        JButton btnBatalSemua = new JButton("Kosongkan Keranjang");
        btnBatalSemua.addActionListener(e -> {
            if (transaksiAktif != null && !transaksiAktif.isLunas()) {
                mulaiTransaksiBaru();
            }
        });
        pnlTop.add(btnBatalSemua, BorderLayout.EAST);
        pnl.add(pnlTop, BorderLayout.NORTH);

        // Tabel Keranjang
        String[] cols = {"Kode", "Nama Barang", "Qty", "Harga", "Subtotal"};
        modelKeranjang = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tabelKeranjang = new JTable(modelKeranjang);
        tabelKeranjang.setRowHeight(24);

        JPanel pnlTabelKeranjang = new JPanel(new BorderLayout());
        pnlTabelKeranjang.add(new JScrollPane(tabelKeranjang), BorderLayout.CENTER);

        // Tombol Ubah / Hapus Item
        JPanel pnlAksiKeranjang = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 5));
        JButton btnUbahQty = new JButton("Ubah Jumlah");
        btnUbahQty.addActionListener(e -> ubahJumlahItemTerpilih());

        JButton btnHapusItem = new JButton("Hapus Item");
        btnHapusItem.addActionListener(e -> hapusItemTerpilih());

        pnlAksiKeranjang.add(btnUbahQty);
        pnlAksiKeranjang.add(btnHapusItem);
        pnlTabelKeranjang.add(pnlAksiKeranjang, BorderLayout.SOUTH);

        pnl.add(pnlTabelKeranjang, BorderLayout.CENTER);

        // Bagian Bawah: Ringkasan & Form Pembayaran
        JPanel pnlBottom = new JPanel();
        pnlBottom.setLayout(new BoxLayout(pnlBottom, BoxLayout.Y_AXIS));

        // Panel Ringkasan Harga
        JPanel pnlRingkasan = new JPanel(new GridLayout(3, 2, 8, 4));
        pnlRingkasan.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createTitledBorder("Ringkasan Belanja"),
            BorderFactory.createEmptyBorder(6, 10, 6, 10)
        ));

        pnlRingkasan.add(new JLabel("Subtotal:"));
        lblSubtotal = new JLabel("Rp 0", SwingConstants.RIGHT);
        lblSubtotal.setFont(new Font("SansSerif", Font.PLAIN, 13));
        pnlRingkasan.add(lblSubtotal);

        pnlRingkasan.add(new JLabel("Diskon 5% (Total > Rp100.000):"));
        lblDiskon = new JLabel("Rp 0", SwingConstants.RIGHT);
        lblDiskon.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblDiskon.setForeground(new Color(34, 139, 34));
        pnlRingkasan.add(lblDiskon);

        pnlRingkasan.add(new JLabel("TOTAL AKHIR:"));
        lblTotalAkhir = new JLabel("Rp 0", SwingConstants.RIGHT);
        lblTotalAkhir.setFont(new Font("SansSerif", Font.BOLD, 16));
        lblTotalAkhir.setForeground(new Color(178, 34, 34));
        pnlRingkasan.add(lblTotalAkhir);

        pnlBottom.add(pnlRingkasan);
        pnlBottom.add(Box.createVerticalStrut(8));

        // Panel Pembayaran
        JPanel pnlBayar = new JPanel(new GridLayout(4, 2, 8, 8));
        pnlBayar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createTitledBorder("Pembayaran"),
            BorderFactory.createEmptyBorder(6, 10, 6, 10)
        ));

        pnlBayar.add(new JLabel("Metode Pembayaran:"));
        cmbMetode = new JComboBox<>(new String[]{"Tunai", "QRIS", "Transfer Bank"});
        cmbMetode.addActionListener(e -> {
            String m = (String) cmbMetode.getSelectedItem();
            if ("Tunai".equals(m)) {
                txtNominalBayar.setEnabled(true);
            } else {
                if (transaksiAktif != null) {
                    txtNominalBayar.setText(String.valueOf((long) transaksiAktif.getTotalAkhir()));
                }
                txtNominalBayar.setEnabled(false);
            }
            hitungKembalian();
        });
        pnlBayar.add(cmbMetode);

        pnlBayar.add(new JLabel("Nominal Bayar / Diterima:"));
        txtNominalBayar = new JTextField();
        txtNominalBayar.setFont(new Font("SansSerif", Font.BOLD, 13));
        txtNominalBayar.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { hitungKembalian(); }
            @Override public void removeUpdate(DocumentEvent e) { hitungKembalian(); }
            @Override public void changedUpdate(DocumentEvent e) { hitungKembalian(); }
        });
        pnlBayar.add(txtNominalBayar);

        pnlBayar.add(new JLabel("Kembalian:"));
        lblKembalian = new JLabel("Rp 0", SwingConstants.RIGHT);
        lblKembalian.setFont(new Font("SansSerif", Font.BOLD, 13));
        pnlBayar.add(lblKembalian);

        btnBayar = new JButton("Bayar & Cetak Struk");
        btnBayar.setBackground(new Color(30, 144, 255));
        btnBayar.setForeground(Color.WHITE);
        btnBayar.setFont(new Font("SansSerif", Font.BOLD, 14));
        btnBayar.addActionListener(e -> prosesBayar());
        pnlBayar.add(new JLabel()); // Spacer
        pnlBayar.add(btnBayar);

        pnlBottom.add(pnlBayar);
        pnl.add(pnlBottom, BorderLayout.SOUTH);

        return pnl;
    }

    private void filterKatalog() {
        String keyword = txtCari != null ? txtCari.getText().trim().toLowerCase() : "";
        modelKatalog.setRowCount(0);
        for (Barang b : daftarBarang) {
            if (!b.isAktif()) continue;
            boolean match = keyword.isEmpty() ||
                            b.getNamaBarang().toLowerCase().contains(keyword) ||
                            b.getKodeBarang().toLowerCase().contains(keyword) ||
                            b.getKategori().toLowerCase().contains(keyword);
            if (match) {
                String stokLabel = String.valueOf(b.getStok());
                if (b.isStokMenipis()) {
                    stokLabel += " [Menipis!]";
                }
                modelKatalog.addRow(new Object[]{
                    b.getKodeBarang(),
                    b.getNamaBarang(),
                    "Rp " + Struk.formatRupiah(b.getHargaJual()),
                    stokLabel,
                    b.getSatuan()
                });
            }
        }
    }

    private void tambahKeKeranjang(String kodeBarang, int qty) {
        if (shiftAktif == null || !shiftAktif.isAktif()) {
            JOptionPane.showMessageDialog(this, "Shift kasir belum dibuka! Silakan buka shift terlebih dahulu.", "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Barang target = null;
        for (Barang b : daftarBarang) {
            if (b.getKodeBarang().equals(kodeBarang)) {
                target = b;
                break;
            }
        }
        if (target == null) return;

        try {
            transaksiAktif.tambahBarang(target, qty);
            perbaruiTabelKeranjang();
            perbaruiRingkasan();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Kesalahan Transaksi", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void ubahJumlahItemTerpilih() {
        int row = tabelKeranjang.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Pilih item di keranjang yang ingin diubah!", "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String kode = (String) modelKeranjang.getValueAt(row, 0);
        String input = JOptionPane.showInputDialog(this, "Masukkan jumlah baru (0 untuk menghapus):", modelKeranjang.getValueAt(row, 2));
        if (input != null) {
            try {
                int baru = Integer.parseInt(input.trim());
                transaksiAktif.ubahJumlahBarang(kode, baru);
                perbaruiTabelKeranjang();
                perbaruiRingkasan();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Kesalahan", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void hapusItemTerpilih() {
        int row = tabelKeranjang.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Pilih item di keranjang yang ingin dihapus!", "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String kode = (String) modelKeranjang.getValueAt(row, 0);
        transaksiAktif.hapusBarang(kode);
        perbaruiTabelKeranjang();
        perbaruiRingkasan();
    }

    private void perbaruiTabelKeranjang() {
        modelKeranjang.setRowCount(0);
        if (transaksiAktif == null) return;
        for (DetailTransaksi d : transaksiAktif.getDaftarDetail()) {
            modelKeranjang.addRow(new Object[]{
                d.getBarang().getKodeBarang(),
                d.getBarang().getNamaBarang(),
                d.getJumlah(),
                "Rp " + Struk.formatRupiah(d.getHargaSatuan()),
                "Rp " + Struk.formatRupiah(d.getSubtotal())
            });
        }
    }

    private void perbaruiRingkasan() {
        if (transaksiAktif == null) {
            lblSubtotal.setText("Rp 0");
            lblDiskon.setText("Rp 0");
            lblTotalAkhir.setText("Rp 0");
            return;
        }

        lblSubtotal.setText("Rp " + Struk.formatRupiah(transaksiAktif.getSubtotal()));
        if (transaksiAktif.getDiskon() > 0) {
            lblDiskon.setText("-Rp " + Struk.formatRupiah(transaksiAktif.getDiskon()));
            lblDiskon.setForeground(new Color(34, 139, 34));
        } else {
            lblDiskon.setText("Rp 0 (Min. Rp 100.000)");
            lblDiskon.setForeground(Color.GRAY);
        }
        lblTotalAkhir.setText("Rp " + Struk.formatRupiah(transaksiAktif.getTotalAkhir()));
        hitungKembalian();
    }

    private void hitungKembalian() {
        if (transaksiAktif == null) return;
        String m = (String) cmbMetode.getSelectedItem();
        if (!"Tunai".equals(m)) {
            lblKembalian.setText("Rp 0");
            lblKembalian.setForeground(Color.BLACK);
            return;
        }

        try {
            double bayar = Double.parseDouble(txtNominalBayar.getText().trim());
            double kembalian = bayar - transaksiAktif.getTotalAkhir();
            if (kembalian >= 0) {
                lblKembalian.setText("Rp " + Struk.formatRupiah(kembalian));
                lblKembalian.setForeground(new Color(34, 139, 34));
            } else {
                lblKembalian.setText("Kurang: Rp " + Struk.formatRupiah(Math.abs(kembalian)));
                lblKembalian.setForeground(new Color(205, 38, 38));
            }
        } catch (NumberFormatException e) {
            lblKembalian.setText("-");
            lblKembalian.setForeground(Color.BLACK);
        }
    }

    private void prosesBayar() {
        if (shiftAktif == null || !shiftAktif.isAktif()) {
            JOptionPane.showMessageDialog(this, "Shift kasir belum dibuka!", "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (transaksiAktif == null || transaksiAktif.getDaftarDetail().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Keranjang belanja masih kosong!", "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String metode = (String) cmbMetode.getSelectedItem();
        Pembayaran pembayaran;

        if ("Tunai".equals(metode)) {
            try {
                double nominal = Double.parseDouble(txtNominalBayar.getText().trim());
                pembayaran = new PembayaranTunai(transaksiAktif.getTotalAkhir(), nominal);
                if (!pembayaran.validasi()) {
                    JOptionPane.showMessageDialog(this, 
                        "Pembayaran tunai ditolak! Uang yang diberikan (Rp " + Struk.formatRupiah(nominal) + 
                        ") kurang dari total belanja (Rp " + Struk.formatRupiah(transaksiAktif.getTotalAkhir()) + ").", 
                        "Validasi Aturan Bisnis #4", JOptionPane.ERROR_MESSAGE);
                    return;
                }
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(this, "Masukkan angka nominal tunai yang valid!", "Kesalahan", JOptionPane.ERROR_MESSAGE);
                return;
            }
        } else {
            pembayaran = new PembayaranNonTunai(metode, transaksiAktif.getTotalAkhir(), "REF-" + System.currentTimeMillis());
        }

        try {
            // Selesaikan transaksi (kurangi stok & jadikan immutable)
            transaksiAktif.selesaikanTransaksi(pembayaran);

            // Masukkan transaksi ke antrean lokal dan daftar transaksi lokal
            antrean.enqueue(transaksiAktif);
            daftarTransaksiLokal.add(transaksiAktif);

            // Catat ke shift kasir
            shiftAktif.catatTransaksi(transaksiAktif);

            // Simpan pembaruan stok barang dan transaksi ke JSON lokal
            if (fileBarang != null) PenyimpananLokal.simpanBarang(fileBarang, daftarBarang);
            if (fileTransaksi != null) PenyimpananLokal.simpanTransaksiLokal(fileTransaksi, daftarTransaksiLokal);

            // Cetak struk satu kali (sesuai Tugas 4)
            Struk.cetakKeFile(transaksiAktif, folderStruk);

            // Coba sinkronisasi langsung ke server jika online
            syncService.sinkronisasiSekarang();

            // Refresh tabel katalog (stok sudah terpotong)
            filterKatalog();

            // Tampilkan popup struk belanja
            Frame parent = (Frame) SwingUtilities.getWindowAncestor(this);
            StrukDialog dialog = new StrukDialog(parent, transaksiAktif, folderStruk);
            dialog.setVisible(true);

            // Beri notifikasi callback
            if (onTransaksiSelesai != null) {
                onTransaksiSelesai.accept(transaksiAktif);
            }

            // Naikkan counter transaksi dan siapkan transaksi baru untuk pembeli berikutnya
            counterTrxHariIni++;
            mulaiTransaksiBaru();

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Gagal memproses transaksi: " + ex.getMessage(), "Kesalahan", JOptionPane.ERROR_MESSAGE);
        }
    }
}
