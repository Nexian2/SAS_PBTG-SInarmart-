package com.sinarmart.pos.gui;

import com.sinarmart.pos.model.Barang;
import com.sinarmart.pos.model.DetailTransaksi;
import com.sinarmart.pos.model.Pembayaran;
import com.sinarmart.pos.model.PembayaranNonTunai;
import com.sinarmart.pos.model.PembayaranTunai;
import com.sinarmart.pos.model.Shift;
import com.sinarmart.pos.model.Transaksi;
import com.sinarmart.pos.service.AntreanKirim;
import com.sinarmart.pos.service.DatabaseLokal;
import com.sinarmart.pos.service.PenomoranTransaksi;
import com.sinarmart.pos.service.SinkronisasiService;
import com.sinarmart.pos.service.Struk;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.util.List;
import java.util.function.Consumer;

/**
 * Layar kasir (P3/P4): pemindaian barcode, pencarian nama barang, keranjang,
 * perhitungan diskon otomatis, pembayaran tunai/non-tunai, dan struk.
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

    private JTextField txtCari;
    private JTextField txtBarcode;
    private JTable tabelKatalog;
    private DefaultTableModel modelKatalog;

    private JTable tabelKeranjang;
    private DefaultTableModel modelKeranjang;

    private JLabel lblNoTrx;
    private JLabel lblShiftStatus;
    private JLabel lblSubtotal;
    private JLabel lblDiskon;
    private JLabel lblTotalAkhir;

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

        setLayout(new GridBagLayout());
        setBackground(Tema.BG);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0.56;
        gbc.weighty = 1;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.insets = new Insets(0, 0, 0, 14);
        add(buatPanelKatalog(), gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.44;
        gbc.insets = new Insets(0, 0, 0, 0);
        add(buatPanelKeranjangDanBayar(), gbc);
    }

    public void setShiftAktif(Shift shift) {
        this.shiftAktif = shift;
        mulaiTransaksiBaru();
        perbaruiStatusShift();
    }

    /** Dipanggil setelah admin gudang mengubah data barang. */
    public void perbaruiKatalog() {
        if (modelKatalog != null) {
            filterKatalog();
        }
        perbaruiRingkasan();
    }

    private void perbaruiStatusShift() {
        if (lblShiftStatus == null) {
            return;
        }
        if (shiftAktif != null && shiftAktif.isAktif()) {
            lblShiftStatus.setText("Shift " + shiftAktif.getNomorShift() + " • "
                + shiftAktif.getNamaKasir() + " • Kas laci Rp "
                + Struk.formatRupiah(shiftAktif.getModalAwal()));
            lblShiftStatus.setForeground(Tema.TEKS);
        } else {
            lblShiftStatus.setText("Shift belum dibuka. Buka shift dari header.");
            lblShiftStatus.setForeground(Tema.MERAH);
        }
        if (btnBayar != null) {
            btnBayar.setEnabled(shiftAktif != null && shiftAktif.isAktif());
        }
    }

    private void mulaiTransaksiBaru() {
        if (shiftAktif == null || !shiftAktif.isAktif()) {
            transaksiAktif = null;
            if (lblNoTrx != null) {
                lblNoTrx.setText("Shift Belum Dibuka");
            }
            if (modelKeranjang != null) {
                modelKeranjang.setRowCount(0);
            }
            perbaruiRingkasan();
            return;
        }

        String noTrx = PenomoranTransaksi.berikutnya(
            daftarTransaksiLokal, java.time.LocalDate.now());
        transaksiAktif = new Transaksi(noTrx, shiftAktif.getNamaKasir());

        if (lblNoTrx != null) {
            lblNoTrx.setText("No. " + noTrx);
        }
        if (modelKeranjang != null) {
            modelKeranjang.setRowCount(0);
        }
        if (txtNominalBayar != null) {
            txtNominalBayar.setText("");
        }
        perbaruiRingkasan();
    }

    private JPanel buatPanelKatalog() {
        Tema.PanelKartu pnl = Tema.kartu(new BorderLayout(0, 10));
        pnl.setBorder(new javax.swing.border.EmptyBorder(18, 20, 16, 20));

        JPanel kepala = Tema.transparan();
        kepala.setLayout(new BoxLayout(kepala, BoxLayout.Y_AXIS));
        kepala.add(Tema.judul("Katalog Barang", 15f));
        kepala.add(Box.createVerticalStrut(3));
        kepala.add(Tema.lembut("Scan barcode atau cari nama barang, lalu tambahkan ke keranjang.", 10.5f));
        kepala.add(Box.createVerticalStrut(10));

        JPanel isiAtas = Tema.transparan();
        isiAtas.setLayout(new BoxLayout(isiAtas, BoxLayout.Y_AXIS));

        JPanel barisScan = Tema.transparan(new BorderLayout(7, 0));
        txtBarcode = new JTextField();
        Tema.gayaField(txtBarcode);
        txtBarcode.setToolTipText("Arahkan scanner atau ketik barcode lalu tekan Enter");
        JLabel lblScan = Tema.lembut("Barcode", 10f);
        lblScan.setFont(Tema.font(Font.BOLD, 10f));
        JPanel wadahScan = Tema.transparan();
        wadahScan.setLayout(new BoxLayout(wadahScan, BoxLayout.Y_AXIS));
        wadahScan.add(lblScan);
        wadahScan.add(Box.createVerticalStrut(3));
        wadahScan.add(txtBarcode);
        barisScan.add(wadahScan, BorderLayout.CENTER);
        JButton btnScan = Tema.tombolLembut("Tambah");
        btnScan.addActionListener(e -> prosesBarcode());
        barisScan.add(btnScan, BorderLayout.EAST);
        isiAtas.add(barisScan);
        isiAtas.add(Box.createVerticalStrut(8));

        JPanel barisCari = Tema.transparan(new BorderLayout(7, 0));
        txtCari = new JTextField();
        Tema.gayaField(txtCari);
        txtCari.setToolTipText("Cari nama atau barcode barang");
        JLabel lblCari = Tema.lembut("Cari Barang (nama/barcode)", 10f);
        lblCari.setFont(Tema.font(Font.BOLD, 10f));
        JPanel wadahCari = Tema.transparan();
        wadahCari.setLayout(new BoxLayout(wadahCari, BoxLayout.Y_AXIS));
        wadahCari.add(lblCari);
        wadahCari.add(Box.createVerticalStrut(3));
        wadahCari.add(txtCari);
        txtCari.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filterKatalog(); }
            @Override public void removeUpdate(DocumentEvent e) { filterKatalog(); }
            @Override public void changedUpdate(DocumentEvent e) { filterKatalog(); }
        });
        barisCari.add(wadahCari, BorderLayout.CENTER);
        isiAtas.add(barisCari);
        kepala.add(isiAtas);
        pnl.add(kepala, BorderLayout.NORTH);

        String[] cols = {"Barcode", "Nama Barang", "Harga", "Stok", "Satuan"};
        modelKatalog = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tabelKatalog = new JTable(modelKatalog);
        Tema.gayaTabel(tabelKatalog);
        tabelKatalog.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabelKatalog.getColumnModel().getColumn(1).setPreferredWidth(190);
        tabelKatalog.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2 && tabelKatalog.getSelectedRow() != -1) {
                    tambahBarisKatalog(1);
                }
            }
        });

        JPanel tengah = Tema.transparan(new BorderLayout(0, 8));
        tengah.add(Tema.gulir(tabelKatalog), BorderLayout.CENTER);
        pnl.add(tengah, BorderLayout.CENTER);

        JPanel bawah = Tema.transparan(new BorderLayout(8, 6));
        JLabel info = Tema.lembut("Enter pada barcode menambah 1 item. "
            + "Klik dua kali baris untuk menambah.", 10f);
        bawah.add(info, BorderLayout.NORTH);

        JPanel aksi = Tema.transparan(new FlowLayout(FlowLayout.RIGHT, 7, 0));
        JLabel lblQty = Tema.lembut("Jumlah:", 11.5f);
        JSpinner spinQty = new JSpinner(new SpinnerNumberModel(1, 1, 999, 1));
        spinQty.setFont(Tema.font(13f));
        spinQty.setPreferredSize(new Dimension(64, 34));
        JButton btnTambah = Tema.tombolUtama("Tambah ke Keranjang");
        btnTambah.addActionListener(e -> tambahBarisKatalog((Integer) spinQty.getValue()));
        aksi.add(lblQty);
        aksi.add(spinQty);
        aksi.add(btnTambah);
        bawah.add(aksi, BorderLayout.SOUTH);
        pnl.add(bawah, BorderLayout.SOUTH);

        txtBarcode.addActionListener(e -> prosesBarcode());
        filterKatalog();
        return pnl;
    }

    private JPanel buatPanelKeranjangDanBayar() {
        Tema.PanelKartu pnl = Tema.kartu(new BorderLayout(0, 10));
        pnl.setBorder(new javax.swing.border.EmptyBorder(18, 20, 16, 20));

        JPanel kepala = Tema.transparan(new BorderLayout());
        JPanel teks = Tema.transparan();
        teks.setLayout(new BoxLayout(teks, BoxLayout.Y_AXIS));
        teks.add(Tema.judul("Keranjang Belanja", 15f));
        lblNoTrx = Tema.lembut("No. -", 10.5f);
        teks.add(Box.createVerticalStrut(3));
        teks.add(lblNoTrx);
        kepala.add(teks, BorderLayout.WEST);

        JButton btnKosongkan = Tema.tombolGaris("Kosongkan");
        btnKosongkan.addActionListener(e -> {
            if (transaksiAktif != null && !transaksiAktif.isLunas()) {
                mulaiTransaksiBaru();
            }
        });
        kepala.add(btnKosongkan, BorderLayout.EAST);
        pnl.add(kepala, BorderLayout.NORTH);

        lblShiftStatus = Tema.lembut("Shift belum dibuka.", 10.5f);
        lblShiftStatus.setBorder(new javax.swing.border.EmptyBorder(0, 0, 4, 0));

        String[] cols = {"Barcode", "Nama Barang", "Qty", "Harga", "Subtotal"};
        modelKeranjang = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tabelKeranjang = new JTable(modelKeranjang);
        Tema.gayaTabel(tabelKeranjang);
        tabelKeranjang.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabelKeranjang.getColumnModel().getColumn(1).setPreferredWidth(150);

        JPanel tengah = Tema.transparan(new BorderLayout(0, 8));
        tengah.add(lblShiftStatus, BorderLayout.NORTH);
        tengah.add(Tema.gulir(tabelKeranjang), BorderLayout.CENTER);

        JPanel aksiKeranjang = Tema.transparan(new FlowLayout(FlowLayout.LEFT, 7, 4));
        JButton btnUbahQty = Tema.tombolGaris("Ubah Qty");
        btnUbahQty.addActionListener(e -> ubahJumlahItemTerpilih());
        JButton btnHapusItem = Tema.tombolGaris("Hapus Item");
        btnHapusItem.addActionListener(e -> hapusItemTerpilih());
        aksiKeranjang.add(btnUbahQty);
        aksiKeranjang.add(btnHapusItem);
        tengah.add(aksiKeranjang, BorderLayout.SOUTH);
        pnl.add(tengah, BorderLayout.CENTER);

        JPanel bawah = Tema.transparan();
        bawah.setLayout(new BoxLayout(bawah, BoxLayout.Y_AXIS));

        Tema.PanelKartu kartuRingkasan = Tema.kartu(new GridLayout(3, 2, 8, 3));
        kartuRingkasan.setWarnaKartu(new Color(248, 251, 255));
        kartuRingkasan.setBorder(new javax.swing.border.EmptyBorder(11, 14, 11, 14));
        kartuRingkasan.add(Tema.lembut("Subtotal", 11.5f));
        lblSubtotal = Tema.teks("Rp 0", 12.5f);
        lblSubtotal.setHorizontalAlignment(SwingConstants.RIGHT);
        kartuRingkasan.add(lblSubtotal);
        kartuRingkasan.add(Tema.lembut("Diskon 5% (belanja > Rp 100.000)", 11.5f));
        lblDiskon = Tema.teks("Rp 0", 12.5f);
        lblDiskon.setHorizontalAlignment(SwingConstants.RIGHT);
        kartuRingkasan.add(lblDiskon);
        JLabel lblTotalLabel = Tema.judul("TOTAL", 12f);
        kartuRingkasan.add(lblTotalLabel);
        lblTotalAkhir = new JLabel("Rp 0");
        lblTotalAkhir.setFont(Tema.font(Font.BOLD, 19f));
        lblTotalAkhir.setForeground(Tema.NAVY);
        lblTotalAkhir.setHorizontalAlignment(SwingConstants.RIGHT);
        kartuRingkasan.add(lblTotalAkhir);
        bawah.add(kartuRingkasan);
        bawah.add(Box.createVerticalStrut(10));

        Tema.PanelKartu kartuBayar = Tema.kartu(new BorderLayout(0, 8));
        kartuBayar.setBorder(new javax.swing.border.EmptyBorder(12, 14, 12, 14));

        JPanel formBayar = Tema.transparan(new GridLayout(3, 2, 8, 8));
        formBayar.add(Tema.lembut("Metode", 11.5f));
        cmbMetode = new JComboBox<>(new String[]{"Tunai", "QRIS", "Transfer Bank"});
        Tema.gayaCombo(cmbMetode);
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
        formBayar.add(cmbMetode);

        formBayar.add(Tema.lembut("Nominal Bayar (Rp)", 11.5f));
        txtNominalBayar = new JTextField();
        Tema.gayaField(txtNominalBayar);
        txtNominalBayar.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { hitungKembalian(); }
            @Override public void removeUpdate(DocumentEvent e) { hitungKembalian(); }
            @Override public void changedUpdate(DocumentEvent e) { hitungKembalian(); }
        });
        formBayar.add(txtNominalBayar);

        formBayar.add(Tema.lembut("Kembalian", 11.5f));
        lblKembalian = new JLabel("Rp 0");
        lblKembalian.setFont(Tema.font(Font.BOLD, 13.5f));
        lblKembalian.setHorizontalAlignment(SwingConstants.RIGHT);
        formBayar.add(lblKembalian);
        kartuBayar.add(formBayar, BorderLayout.NORTH);

        JPanel uangCepat = Tema.transparan(new FlowLayout(FlowLayout.LEFT, 6, 0));
        JButton btnPas = Tema.tombolGaris("Uang Pas");
        btnPas.addActionListener(e -> isiNominal(totalSaatIni()));
        JButton btn50 = Tema.tombolGaris("Rp 50.000");
        btn50.addActionListener(e -> isiNominal(50_000));
        JButton btn100 = Tema.tombolGaris("Rp 100.000");
        btn100.addActionListener(e -> isiNominal(100_000));
        uangCepat.add(btnPas);
        uangCepat.add(btn50);
        uangCepat.add(btn100);
        kartuBayar.add(uangCepat, BorderLayout.CENTER);

        btnBayar = Tema.tombolUtama("Bayar & Cetak Struk");
        btnBayar.setFont(Tema.font(Font.BOLD, 13f));
        btnBayar.addActionListener(e -> prosesBayar());
        kartuBayar.add(btnBayar, BorderLayout.SOUTH);

        bawah.add(kartuBayar);
        pnl.add(bawah, BorderLayout.SOUTH);
        return pnl;
    }

    private double totalSaatIni() {
        return transaksiAktif != null ? transaksiAktif.getTotalAkhir() : 0;
    }

    private void isiNominal(double nominal) {
        txtNominalBayar.setEnabled(true);
        txtNominalBayar.setText(String.valueOf((long) nominal));
    }

    private void prosesBarcode() {
        if (txtBarcode == null) {
            return;
        }
        String kode = txtBarcode.getText().trim();
        if (kode.isEmpty()) {
            return;
        }
        if (shiftAktif == null || !shiftAktif.isAktif()) {
            JOptionPane.showMessageDialog(this, "Shift kasir belum dibuka",
                "Peringatan", JOptionPane.WARNING_MESSAGE);
            txtBarcode.selectAll();
            return;
        }
        Barang target = null;
        for (Barang b : daftarBarang) {
            if (b.isAktif() && b.getKodeBarang().equalsIgnoreCase(kode)) {
                target = b;
                break;
            }
        }
        if (target == null) {
            Toolkit.getDefaultToolkit().beep();
            JOptionPane.showMessageDialog(this,
                "Barcode \"" + kode + "\" tidak ditemukan pada katalog.",
                "Barang Tidak Ditemukan", JOptionPane.WARNING_MESSAGE);
            txtBarcode.selectAll();
            txtBarcode.requestFocusInWindow();
            return;
        }
        tambahKeKeranjang(target.getKodeBarang(), 1);
        txtBarcode.setText("");
        txtBarcode.requestFocusInWindow();
    }

    private void tambahBarisKatalog(int qty) {
        int row = tabelKatalog.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Pilih barang terlebih dahulu",
                "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int modelRow = tabelKatalog.convertRowIndexToModel(row);
        String kode = (String) modelKatalog.getValueAt(modelRow, 0);
        tambahKeKeranjang(kode, qty);
    }

    private void filterKatalog() {
        String keyword = txtCari != null ? txtCari.getText().trim().toLowerCase() : "";
        modelKatalog.setRowCount(0);
        for (Barang b : daftarBarang) {
            if (!b.isAktif()) {
                continue;
            }
            boolean match = keyword.isEmpty()
                || b.getNamaBarang().toLowerCase().contains(keyword)
                || b.getKodeBarang().toLowerCase().contains(keyword)
                || (b.getKategori() != null && b.getKategori().toLowerCase().contains(keyword));
            if (!match) {
                continue;
            }
            String stokLabel = String.valueOf(b.getStok());
            if (b.isStokMenipis()) {
                stokLabel += " (Menipis)";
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

    private void tambahKeKeranjang(String kodeBarang, int qty) {
        if (shiftAktif == null || !shiftAktif.isAktif() || transaksiAktif == null) {
            JOptionPane.showMessageDialog(this, "Shift kasir belum dibuka",
                "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Barang target = null;
        for (Barang b : daftarBarang) {
            if (b.getKodeBarang().equals(kodeBarang)) {
                target = b;
                break;
            }
        }
        if (target == null) {
            return;
        }

        try {
            transaksiAktif.tambahBarang(target, qty);
            perbaruiTabelKeranjang();
            perbaruiRingkasan();
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                "Jumlah Ditolak", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void ubahJumlahItemTerpilih() {
        int row = tabelKeranjang.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Pilih item terlebih dahulu",
                "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int modelRow = tabelKeranjang.convertRowIndexToModel(row);
        String kode = (String) modelKeranjang.getValueAt(modelRow, 0);
        String input = JOptionPane.showInputDialog(this, "Jumlah baru:",
            modelKeranjang.getValueAt(modelRow, 2));
        if (input == null) {
            return;
        }
        try {
            int baru = Integer.parseInt(input.trim());
            transaksiAktif.ubahJumlahBarang(kode, baru);
            perbaruiTabelKeranjang();
            perbaruiRingkasan();
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                "Perubahan Ditolak", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void hapusItemTerpilih() {
        int row = tabelKeranjang.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Pilih item terlebih dahulu",
                "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int modelRow = tabelKeranjang.convertRowIndexToModel(row);
        String kode = (String) modelKeranjang.getValueAt(modelRow, 0);
        transaksiAktif.hapusBarang(kode);
        perbaruiTabelKeranjang();
        perbaruiRingkasan();
    }

    private void perbaruiTabelKeranjang() {
        modelKeranjang.setRowCount(0);
        if (transaksiAktif == null) {
            return;
        }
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
            if (btnBayar != null) {
                btnBayar.setEnabled(false);
            }
            return;
        }

        lblSubtotal.setText("Rp " + Struk.formatRupiah(transaksiAktif.getSubtotal()));
        if (transaksiAktif.getDiskon() > 0) {
            lblDiskon.setText("-Rp " + Struk.formatRupiah(transaksiAktif.getDiskon()));
            lblDiskon.setForeground(Tema.TEKS);
        } else {
            lblDiskon.setText("Rp 0");
            lblDiskon.setForeground(Tema.TEKS);
        }
        lblTotalAkhir.setText("Rp " + Struk.formatRupiah(transaksiAktif.getTotalAkhir()));
        if (btnBayar != null) {
            btnBayar.setEnabled(shiftAktif != null && shiftAktif.isAktif());
        }
        hitungKembalian();
    }

    private void hitungKembalian() {
        if (transaksiAktif == null || cmbMetode == null || txtNominalBayar == null) {
            return;
        }
        String m = (String) cmbMetode.getSelectedItem();
        if (!"Tunai".equals(m)) {
            lblKembalian.setText("Rp 0");
            lblKembalian.setForeground(Tema.TEKS);
            return;
        }

        try {
            double bayar = Double.parseDouble(txtNominalBayar.getText().trim());
            double kembalian = bayar - transaksiAktif.getTotalAkhir();
            if (kembalian >= 0) {
                lblKembalian.setText("Rp " + Struk.formatRupiah(kembalian));
                lblKembalian.setForeground(Tema.TEKS);
            } else {
                lblKembalian.setText("Kurang Rp " + Struk.formatRupiah(Math.abs(kembalian)));
                lblKembalian.setForeground(Tema.MERAH);
            }
        } catch (NumberFormatException e) {
            lblKembalian.setText("-");
            lblKembalian.setForeground(Tema.TEKS_LEMBUT);
        }
    }

    private void prosesBayar() {
        if (shiftAktif == null || !shiftAktif.isAktif()) {
            JOptionPane.showMessageDialog(this, "Shift kasir belum dibuka",
                "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (transaksiAktif == null || transaksiAktif.getDaftarDetail().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Keranjang belanja kosong",
                "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String metode = (String) cmbMetode.getSelectedItem();
        Pembayaran pembayaran;

        if ("Tunai".equals(metode)) {
            double nominal;
            try {
                nominal = Double.parseDouble(txtNominalBayar.getText().trim());
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(this, "Masukkan nominal tunai yang valid",
                    "Nominal Salah", JOptionPane.ERROR_MESSAGE);
                return;
            }
            pembayaran = new PembayaranTunai(transaksiAktif.getTotalAkhir(), nominal);
            if (!pembayaran.validasi()) {
                JOptionPane.showMessageDialog(this,
                    "Uang tunai (Rp " + Struk.formatRupiah(nominal) + ") kurang dari total "
                    + "(Rp " + Struk.formatRupiah(transaksiAktif.getTotalAkhir()) + ").",
                    "Pembayaran Kurang", JOptionPane.ERROR_MESSAGE);
                return;
            }
        } else {
            pembayaran = new PembayaranNonTunai(metode, transaksiAktif.getTotalAkhir(),
                "REF-" + System.currentTimeMillis());
        }

        try {
            transaksiAktif.selesaikanTransaksi(pembayaran);
            antrean.enqueue(transaksiAktif);
            daftarTransaksiLokal.add(transaksiAktif);
            shiftAktif.catatTransaksi(transaksiAktif);

            if (fileBarang != null) {
                DatabaseLokal.simpanBarang(daftarBarang);
            }
            if (fileTransaksi != null) {
                DatabaseLokal.simpanTransaksi(daftarTransaksiLokal);
            }

            Struk.cetakKeFile(transaksiAktif, folderStruk);
            syncService.sinkronisasiSekarang();
            filterKatalog();

            Frame parent = (Frame) SwingUtilities.getWindowAncestor(this);
            StrukDialog dialog = new StrukDialog(parent, transaksiAktif, folderStruk);
            dialog.setVisible(true);

            if (onTransaksiSelesai != null) {
                onTransaksiSelesai.accept(transaksiAktif);
            }

            mulaiTransaksiBaru();

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                "Gagal memproses transaksi: " + ex.getMessage(),
                "Transaksi Gagal", JOptionPane.ERROR_MESSAGE);
        }
    }
}