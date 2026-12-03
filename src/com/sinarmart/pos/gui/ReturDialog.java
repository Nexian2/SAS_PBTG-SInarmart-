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
import java.util.ArrayList;
import java.util.List;

/**
 * Dialog pengajuan retur: kasir memilih barang, jumlah, dan kondisi barang.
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

        setSize(820, 520);
        setLocationRelativeTo(parent);
        setLayout(new BorderLayout(10, 10));

        JPanel pnlAtas = new JPanel(new GridLayout(2, 1));
        pnlAtas.setBorder(BorderFactory.createEmptyBorder(12, 14, 0, 14));
        pnlAtas.add(new JLabel("Transaksi: " + transaksi.getIdTransaksi()
            + " | Kasir: " + transaksi.getNamaKasir()));
        JLabel lblInfo = new JLabel("Isi jumlah retur (0 jika tidak diretur) dan kondisi barang. "
            + "Retur maksimal 2 hari setelah pembelian.");
        lblInfo.setForeground(new Color(120, 130, 140));
        pnlAtas.add(lblInfo);
        add(pnlAtas, BorderLayout.NORTH);

        String[] kolom = {"Kode", "Nama Barang", "Dibeli", "Sisa", "Jumlah Retur",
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
        tabel.setRowHeight(24);
        tabel.getColumnModel().getColumn(1).setPreferredWidth(180);
        tabel.getColumnModel().getColumn(5).setCellEditor(
            new DefaultCellEditor(new JComboBox<>(DetailRetur.Kondisi.values())));
        add(new JScrollPane(tabel), BorderLayout.CENTER);

        JPanel pnlBawah = new JPanel(new BorderLayout(10, 10));
        pnlBawah.setBorder(BorderFactory.createEmptyBorder(0, 14, 12, 14));

        JPanel pnlInfo = new JPanel(new GridLayout(2, 2, 8, 8));
        pnlInfo.add(new JLabel("Total Kembali:"));
        lblTotal = new JLabel("Rp 0");
        pnlInfo.add(lblTotal);
        pnlInfo.add(new JLabel("Kerugian Barang Rusak:"));
        lblKerugian = new JLabel("Rp 0");
        pnlInfo.add(lblKerugian);
        pnlBawah.add(pnlInfo, BorderLayout.NORTH);

        JPanel pnlAlasan = new JPanel(new BorderLayout(6, 0));
        pnlAlasan.add(new JLabel("Alasan Retur:"), BorderLayout.WEST);
        txtAlasan = new JTextField();
        pnlAlasan.add(txtAlasan, BorderLayout.CENTER);
        pnlBawah.add(pnlAlasan, BorderLayout.CENTER);

        JPanel pnlTombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        JButton btnBatal = new JButton("Batal");
        btnBatal.addActionListener(e -> dispose());
        JButton btnAjukan = new JButton("Ajukan Retur");
        btnAjukan.addActionListener(e -> ajukan());
        pnlTombol.add(btnBatal);
        pnlTombol.add(btnAjukan);
        pnlBawah.add(pnlTombol, BorderLayout.SOUTH);

        add(pnlBawah, BorderLayout.SOUTH);
        perbaruiTotal();
    }

    private void perbaruiTotal() {
        double total = 0;
        double kerugian = 0;
        for (int i = 0; i < model.getRowCount(); i++) {
            int qty = (Integer) model.getValueAt(i, 4);
            double subtotal = (Double) model.getValueAt(i, 7);
            total += subtotal;
            if (model.getValueAt(i, 5) == DetailRetur.Kondisi.RUSAK) {
                String kode = (String) model.getValueAt(i, 0);
                for (DetailTransaksi d : transaksi.getDaftarDetail()) {
                    if (d.getBarang().getKodeBarang().equals(kode)) {
                        kerugian += d.getBarang().getHargaBeli() * qty;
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
            if (qty <= 0) continue;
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