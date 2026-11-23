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

    private JTextField txtCari;
    private JTable tabelKatalog;
    private DefaultTableModel modelKatalog;

    private JTable tabelKeranjang;
    private DefaultTableModel modelKeranjang;

    private JLabel lblNoTrx;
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
            if (lblNoTrx != null) lblNoTrx.setText("Shift Belum Dibuka");
            return;
        }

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
        pnl.setBorder(BorderFactory.createTitledBorder("Katalog Barang"));

        JPanel pnlCari = new JPanel(new BorderLayout(5, 0));
        pnlCari.add(new JLabel("Cari: "), BorderLayout.WEST);
        txtCari = new JTextField();
        txtCari.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filterKatalog(); }
            @Override public void removeUpdate(DocumentEvent e) { filterKatalog(); }
            @Override public void changedUpdate(DocumentEvent e) { filterKatalog(); }
        });
        pnlCari.add(txtCari, BorderLayout.CENTER);
        pnl.add(pnlCari, BorderLayout.NORTH);

        String[] cols = {"Kode", "Nama Barang", "Harga", "Stok", "Satuan"};
        modelKatalog = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tabelKatalog = new JTable(modelKatalog);
        tabelKatalog.setRowHeight(24);
        tabelKatalog.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JScrollPane scroll = new JScrollPane(tabelKatalog);
        pnl.add(scroll, BorderLayout.CENTER);

        JPanel pnlBawah = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JLabel lblQty = new JLabel("Jumlah: ");
        JSpinner spinQty = new JSpinner(new SpinnerNumberModel(1, 1, 999, 1));
        JButton btnTambah = new JButton("Tambah ke Keranjang");
        btnTambah.setBackground(new Color(60, 179, 113));
        btnTambah.setForeground(Color.WHITE);
        btnTambah.addActionListener(e -> {
            int row = tabelKatalog.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(this, "Pilih barang terlebih dahulu", "Peringatan", JOptionPane.WARNING_MESSAGE);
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
        pnl.setBorder(BorderFactory.createTitledBorder("Keranjang Belanja"));

        JPanel pnlTop = new JPanel(new BorderLayout());
        lblNoTrx = new JLabel("No Transaksi: -");
        lblNoTrx.setFont(new Font("SansSerif", Font.BOLD, 14));
        pnlTop.add(lblNoTrx, BorderLayout.WEST);

        JButton btnBatalSemua = new JButton("Kosongkan");
        btnBatalSemua.addActionListener(e -> {
            if (transaksiAktif != null && !transaksiAktif.isLunas()) {
                mulaiTransaksiBaru();
            }
        });
        pnlTop.add(btnBatalSemua, BorderLayout.EAST);
        pnl.add(pnlTop, BorderLayout.NORTH);

        String[] cols = {"Kode", "Nama Barang", "Qty", "Harga", "Subtotal"};
        modelKeranjang = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tabelKeranjang = new JTable(modelKeranjang);
        tabelKeranjang.setRowHeight(24);

        JPanel pnlTabelKeranjang = new JPanel(new BorderLayout());
        pnlTabelKeranjang.add(new JScrollPane(tabelKeranjang), BorderLayout.CENTER);

        JPanel pnlAksiKeranjang = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 5));
        JButton btnUbahQty = new JButton("Ubah Qty");
        btnUbahQty.addActionListener(e -> ubahJumlahItemTerpilih());

        JButton btnHapusItem = new JButton("Hapus");
        btnHapusItem.addActionListener(e -> hapusItemTerpilih());

        pnlAksiKeranjang.add(btnUbahQty);
        pnlAksiKeranjang.add(btnHapusItem);
        pnlTabelKeranjang.add(pnlAksiKeranjang, BorderLayout.SOUTH);

        pnl.add(pnlTabelKeranjang, BorderLayout.CENTER);

        JPanel pnlBottom = new JPanel();
        pnlBottom.setLayout(new BoxLayout(pnlBottom, BoxLayout.Y_AXIS));

        JPanel pnlRingkasan = new JPanel(new GridLayout(3, 2, 8, 4));
        pnlRingkasan.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createTitledBorder("Ringkasan"),
            BorderFactory.createEmptyBorder(6, 10, 6, 10)
        ));

        pnlRingkasan.add(new JLabel("Subtotal:"));
        lblSubtotal = new JLabel("Rp 0", SwingConstants.RIGHT);
        lblSubtotal.setFont(new Font("SansSerif", Font.PLAIN, 13));
        pnlRingkasan.add(lblSubtotal);

        pnlRingkasan.add(new JLabel("Diskon (5% jika > Rp100.000):"));
        lblDiskon = new JLabel("Rp 0", SwingConstants.RIGHT);
        lblDiskon.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblDiskon.setForeground(new Color(34, 139, 34));
        pnlRingkasan.add(lblDiskon);

        pnlRingkasan.add(new JLabel("TOTAL:"));
        lblTotalAkhir = new JLabel("Rp 0", SwingConstants.RIGHT);
        lblTotalAkhir.setFont(new Font("SansSerif", Font.BOLD, 16));
        lblTotalAkhir.setForeground(new Color(178, 34, 34));
        pnlRingkasan.add(lblTotalAkhir);

        pnlBottom.add(pnlRingkasan);
        pnlBottom.add(Box.createVerticalStrut(8));

        JPanel pnlBayar = new JPanel(new GridLayout(4, 2, 8, 8));
        pnlBayar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createTitledBorder("Pembayaran"),
            BorderFactory.createEmptyBorder(6, 10, 6, 10)
        ));

        pnlBayar.add(new JLabel("Metode:"));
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

        pnlBayar.add(new JLabel("Nominal Bayar:"));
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
        btnBayar.setFont(new Font("SansSerif", Font.BOLD, 13));
        btnBayar.addActionListener(e -> prosesBayar());
        pnlBayar.add(new JLabel());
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
                    stokLabel += " (Stok Menipis)";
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
            JOptionPane.showMessageDialog(this, "Shift kasir belum dibuka", "Peringatan", JOptionPane.WARNING_MESSAGE);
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
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Peringatan", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void ubahJumlahItemTerpilih() {
        int row = tabelKeranjang.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Pilih item terlebih dahulu", "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String kode = (String) modelKeranjang.getValueAt(row, 0);
        String input = JOptionPane.showInputDialog(this, "Jumlah baru:", modelKeranjang.getValueAt(row, 2));
        if (input != null) {
            try {
                int baru = Integer.parseInt(input.trim());
                transaksiAktif.ubahJumlahBarang(kode, baru);
                perbaruiTabelKeranjang();
                perbaruiRingkasan();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void hapusItemTerpilih() {
        int row = tabelKeranjang.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Pilih item terlebih dahulu", "Peringatan", JOptionPane.WARNING_MESSAGE);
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
            lblDiskon.setText("Rp 0");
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
            JOptionPane.showMessageDialog(this, "Shift kasir belum dibuka", "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (transaksiAktif == null || transaksiAktif.getDaftarDetail().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Keranjang belanja kosong", "Peringatan", JOptionPane.WARNING_MESSAGE);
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
                        "Uang tunai (Rp " + Struk.formatRupiah(nominal) + 
                        ") kurang dari total (Rp " + Struk.formatRupiah(transaksiAktif.getTotalAkhir()) + ").", 
                        "Pembayaran Kurang", JOptionPane.ERROR_MESSAGE);
                    return;
                }
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(this, "Masukkan nominal tunai yang valid", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
        } else {
            pembayaran = new PembayaranNonTunai(metode, transaksiAktif.getTotalAkhir(), "REF-" + System.currentTimeMillis());
        }

        try {
            transaksiAktif.selesaikanTransaksi(pembayaran);
            antrean.enqueue(transaksiAktif);
            daftarTransaksiLokal.add(transaksiAktif);
            shiftAktif.catatTransaksi(transaksiAktif);

            if (fileBarang != null) PenyimpananLokal.simpanBarang(fileBarang, daftarBarang);
            if (fileTransaksi != null) PenyimpananLokal.simpanTransaksiLokal(fileTransaksi, daftarTransaksiLokal);

            Struk.cetakKeFile(transaksiAktif, folderStruk);
            syncService.sinkronisasiSekarang();
            filterKatalog();

            Frame parent = (Frame) SwingUtilities.getWindowAncestor(this);
            StrukDialog dialog = new StrukDialog(parent, transaksiAktif, folderStruk);
            dialog.setVisible(true);

            if (onTransaksiSelesai != null) {
                onTransaksiSelesai.accept(transaksiAktif);
            }

            counterTrxHariIni++;
            mulaiTransaksiBaru();

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Gagal memproses transaksi: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
