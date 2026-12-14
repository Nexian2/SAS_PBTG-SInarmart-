package com.sinarmart.pos.gui;

import com.sinarmart.pos.model.DetailRetur;
import com.sinarmart.pos.model.DetailTransaksi;
import com.sinarmart.pos.model.Retur;
import com.sinarmart.pos.model.Transaksi;
import com.sinarmart.pos.service.ReturService;
import com.sinarmart.pos.service.Struk;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.temporal.ChronoUnit;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Dialog pengajuan retur (P5): kasir memilih barang, jumlah, dan kondisi.
 * Barang baik kembali ke stok; barang rusak dicatat sebagai kerugian.
 */
public class ReturDialog extends JDialog {
    private final Transaksi transaksi;
    private final List<Retur> daftarRetur;
    private final DefaultTableModel model;
    private final JLabel lblTotal;
    private final JLabel lblKerugian;
    private final JTextField txtAlasan;
    private boolean diajukan;

    public ReturDialog(Frame parent, Transaksi transaksi, List<Retur> daftarRetur) {
        super(parent, "Ajukan Retur - " + transaksi.getIdTransaksi(), true);
        this.transaksi = transaksi;
        this.daftarRetur = daftarRetur;
        this.diajukan = false;

        setSize(900, 560);
        setLocationRelativeTo(parent);
        setLayout(new BorderLayout(0, 10));
        getContentPane().setBackground(Tema.BG);

        JPanel atas = Tema.transparan();
        atas.setLayout(new BoxLayout(atas, BoxLayout.Y_AXIS));
        atas.setBorder(new javax.swing.border.EmptyBorder(18, 20, 4, 20));

        JLabel judul = Tema.judul("Ajukan Retur Barang", 19f);
        JLabel info = Tema.lembut("Transaksi: " + transaksi.getIdTransaksi()
            + "  •  Kasir: " + transaksi.getNamaKasir(), 11f);
        long umur = ChronoUnit.DAYS.between(
            transaksi.getWaktuTransaksi().toLocalDate(), LocalDate.now());
        JLabel batas = Tema.lembut("Umur transaksi: " + umur + " hari. "
            + "Retur hanya dapat diajukan maksimal " + ReturService.BATAS_HARI
            + " hari setelah pembelian.", 10.5f);
        batas.setForeground(Tema.KUNING.darker());
        atas.add(judul);
        atas.add(Box.createVerticalStrut(4));
        atas.add(info);
        atas.add(Box.createVerticalStrut(4));
        atas.add(batas);
        add(atas, BorderLayout.NORTH);

        String[] kolom = {"Barcode", "Nama Barang", "Dibeli", "Sisa", "Jumlah Retur",
            "Kondisi", "Harga Satuan", "Subtotal"};
        model = new DefaultTableModel(kolom, 0) {
            @Override public boolean isCellEditable(int r, int c) {
                return c == 4 || c == 5;
            }
            @Override public Class<?> getColumnClass(int c) {
                if (c == 2 || c == 3 || c == 4) return Integer.class;
                if (c == 6 || c == 7) return Double.class;
                if (c == 5) return DetailRetur.Kondisi.class;
                return String.class;
            }
            @Override public void setValueAt(Object value, int row, int col) {
                if (col == 4) {
                    int sisa = (Integer) getValueAt(row, 3);
                    int qty;
                    try {
                        qty = Integer.parseInt(String.valueOf(value).trim());
                    } catch (NumberFormatException e) {
                        qty = 0;
                    }
                    qty = Math.max(0, Math.min(qty, sisa));
                    super.setValueAt(qty, row, col);
                    double harga = (Double) getValueAt(row, 6);
                    super.setValueAt(harga * qty, row, 7);
                    perbaruiTotal();
                    return;
                }
                super.setValueAt(value, row, col);
                perbaruiTotal();
            }
        };

        for (DetailTransaksi d : transaksi.getDaftarDetail()) {
            int sisa = ReturService.sisaBolehRetur(transaksi,
                d.getBarang().getKodeBarang(), daftarRetur);
            model.addRow(new Object[]{
                d.getBarang().getKodeBarang(),
                d.getBarang().getNamaBarang(),
                d.getJumlah(),
                sisa,
                0,
                DetailRetur.Kondisi.BAIK,
                d.getHargaSatuan(),
                0.0
            });
        }

        JTable tabel = new JTable(model);
        Tema.gayaTabel(tabel);
        tabel.getColumnModel().getColumn(1).setPreferredWidth(180);
        tabel.getColumnModel().getColumn(5).setCellEditor(
            new DefaultCellEditor(new JComboBox<>(DetailRetur.Kondisi.values())));

        Tema.PanelKartu kartuTabel = Tema.kartu(new BorderLayout());
        kartuTabel.setBorder(new javax.swing.border.EmptyBorder(4, 20, 4, 20));
        kartuTabel.add(Tema.gulir(tabel), BorderLayout.CENTER);
        add(kartuTabel, BorderLayout.CENTER);

        Tema.PanelKartu bawah = Tema.kartu(new BorderLayout(0, 10));
        bawah.setBorder(new javax.swing.border.EmptyBorder(12, 18, 12, 18));

        JPanel ringkasan = Tema.transparan(new GridLayout(1, 4, 10, 0));
        ringkasan.add(Tema.lembut("Total Kembali", 10.5f));
        lblTotal = new JLabel("Rp 0");
        lblTotal.setFont(Tema.font(Font.BOLD, 15f));
        lblTotal.setForeground(Tema.NAVY);
        ringkasan.add(lblTotal);
        ringkasan.add(Tema.lembut("Kerugian Barang Rusak", 10.5f));
        lblKerugian = new JLabel("Rp 0");
        lblKerugian.setFont(Tema.font(Font.BOLD, 15f));
        lblKerugian.setForeground(Tema.MERAH);
        ringkasan.add(lblKerugian);
        bawah.add(ringkasan, BorderLayout.NORTH);

        JPanel alasan = Tema.transparan(new BorderLayout(8, 0));
        alasan.add(Tema.lembut("Alasan Retur", 10.5f), BorderLayout.WEST);
        txtAlasan = new JTextField();
        Tema.gayaField(txtAlasan);
        alasan.add(txtAlasan, BorderLayout.CENTER);
        bawah.add(alasan, BorderLayout.CENTER);

        JPanel tombol = Tema.transparan(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton btnBatal = Tema.tombolGaris("Batal");
        btnBatal.addActionListener(e -> dispose());
        JButton btnAjukan = Tema.tombolUtama("Ajukan Retur");
        btnAjukan.addActionListener(e -> ajukan());
        tombol.add(btnBatal);
        tombol.add(btnAjukan);
        bawah.add(tombol, BorderLayout.SOUTH);

        add(bawah, BorderLayout.SOUTH);
        perbaruiTotal();
    }

    private void perbaruiTotal() {
        double total = 0;
        double kerugian = 0;
        for (int i = 0; i < model.getRowCount(); i++) {
            int qty = (Integer) model.getValueAt(i, 4);
            double subtotal = (Double) model.getValueAt(i, 7);
            total += subtotal;
            if (model.getValueAt(i, 5) == DetailRetur.Kondisi.RUSAK && qty > 0) {
                String kode = (String) model.getValueAt(i, 0);
                for (DetailTransaksi d : transaksi.getDaftarDetail()) {
                    if (d.getBarang().getKodeBarang().equals(kode)) {
                        kerugian += d.getHargaBeli() * qty;
                        break;
                    }
                }
            }
        }
        lblTotal.setText("Rp " + Struk.formatRupiah(total));
        lblKerugian.setText("Rp " + Struk.formatRupiah(kerugian));
    }

    private void ajukan() {
        int totalQty = 0;
        for (int i = 0; i < model.getRowCount(); i++) {
            totalQty += (Integer) model.getValueAt(i, 4);
        }
        if (totalQty <= 0) {
            JOptionPane.showMessageDialog(this, "Isi minimal satu jumlah retur",
                "Retur Kosong", JOptionPane.WARNING_MESSAGE);
            return;
        }
        diajukan = true;
        dispose();
    }

    public boolean isDiajukan() {
        return diajukan;
    }

    public List<DetailRetur> getDetailRetur() {
        List<DetailRetur> hasil = new ArrayList<>();
        for (int i = 0; i < model.getRowCount(); i++) {
            int qty = (Integer) model.getValueAt(i, 4);
            if (qty <= 0) {
                continue;
            }
            String kode = (String) model.getValueAt(i, 0);
            for (DetailTransaksi d : transaksi.getDaftarDetail()) {
                if (d.getBarang().getKodeBarang().equals(kode)) {
                    hasil.add(new DetailRetur(
                        d.getBarang(), qty,
                        (DetailRetur.Kondisi) model.getValueAt(i, 5),
                        d.getHargaSatuan()));
                    break;
                }
            }
        }
        return hasil;
    }

    public String getAlasan() {
        return txtAlasan.getText().trim();
    }
}