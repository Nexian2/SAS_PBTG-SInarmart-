package com.sinarmart.pos.gui;

import com.sinarmart.pos.model.DetailPesanan;
import com.sinarmart.pos.model.PesananPembelian;
import com.sinarmart.pos.service.Struk;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Dialog konfirmasi penerimaan barang dari pemasok (P2).
 * Admin mencocokkan jumlah fisik dengan faktur sebelum stok ditambah.
 */
public class TerimaPesananDialog extends JDialog {
    private final PesananPembelian pesanan;
    private final JLabel lblTotal;
    private final DefaultTableModel model;
    private final JComboBox<String> cmbMetode;
    private final JTextField txtJatuhTempo;
    private boolean diterima;

    public TerimaPesananDialog(Frame parent, PesananPembelian pesanan) {
        super(parent, "Terima Barang - " + pesanan.getIdPesanan(), true);
        this.pesanan = pesanan;
        this.diterima = false;

        setSize(760, 500);
        setLocationRelativeTo(parent);
        setLayout(new BorderLayout(10, 10));

        JPanel pnlAtas = new JPanel(new GridLayout(2, 1));
        pnlAtas.setBorder(BorderFactory.createEmptyBorder(12, 14, 0, 14));
        JLabel lblInfo = new JLabel("Pemasok: " + pesanan.getNamaPemasok()
            + " | Pesanan: " + pesanan.getIdPesanan());
        JLabel lblPetunjuk = new JLabel("Cocokkan jumlah fisik barang dengan faktur, "
            + "lalu isi kolom Diterima.");
        lblPetunjuk.setForeground(new Color(120, 130, 140));
        pnlAtas.add(lblInfo);
        pnlAtas.add(lblPetunjuk);
        add(pnlAtas, BorderLayout.NORTH);

        String[] kolom = {"Kode", "Nama Barang", "Dipesan", "Diterima", "Harga Beli", "Subtotal"};
        lblTotal = new JLabel("Rp 0");
        model = new DefaultTableModel(kolom, 0) {
            @Override public boolean isCellEditable(int r, int c) { return c == 3; }
            @Override public Class<?> getColumnClass(int c) {
                if (c == 2 || c == 3) return Integer.class;
                if (c == 4 || c == 5) return Double.class;
                return String.class;
            }
            @Override public void setValueAt(Object value, int row, int col) {
                if (col != 3) {
                    super.setValueAt(value, row, col);
                    return;
                }
                int dipesan = (Integer) getValueAt(row, 2);
                int qty;
                try {
                    qty = Integer.parseInt(String.valueOf(value).trim());
                } catch (NumberFormatException e) {
                    qty = dipesan;
                }
                qty = Math.max(0, Math.min(qty, dipesan));
                super.setValueAt(qty, row, col);
                double harga = (Double) getValueAt(row, 4);
                super.setValueAt(harga * qty, row, 5);
                perbaruiTotal();
            }
        };

        for (DetailPesanan d : pesanan.getDaftarDetail()) {
            model.addRow(new Object[]{
                d.getBarang().getKodeBarang(),
                d.getBarang().getNamaBarang(),
                d.getJumlah(),
                d.getJumlah(),
                d.getHargaBeli(),
                d.getHargaBeli() * d.getJumlah()
            });
        }

        JTable tabel = new JTable(model);
        tabel.setRowHeight(24);
        tabel.getColumnModel().getColumn(1).setPreferredWidth(200);
        add(new JScrollPane(tabel), BorderLayout.CENTER);

        JPanel pnlBawah = new JPanel(new BorderLayout(10, 10));
        pnlBawah.setBorder(BorderFactory.createEmptyBorder(0, 14, 12, 14));

        JPanel pnlBayar = new JPanel(new GridLayout(2, 4, 8, 8));
        pnlBayar.add(new JLabel("Pembayaran:"));
        cmbMetode = new JComboBox<>(new String[]{"TUNAI", "UTANG"});
        pnlBayar.add(cmbMetode);
        pnlBayar.add(new JLabel("Jatuh Tempo (yyyy-mm-dd):"));
        txtJatuhTempo = new JTextField(LocalDate.now().plusDays(30).toString());
        pnlBayar.add(txtJatuhTempo);
        pnlBayar.add(new JLabel("Total Diterima:"));
        pnlBayar.add(lblTotal);
        pnlBayar.add(new JLabel());

        cmbMetode.addActionListener(e ->
            txtJatuhTempo.setEnabled("UTANG".equals(cmbMetode.getSelectedItem())));

        pnlBawah.add(pnlBayar, BorderLayout.CENTER);

        JPanel pnlTombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        JButton btnBatal = new JButton("Batal");
        btnBatal.addActionListener(e -> dispose());
        JButton btnTerima = new JButton("Terima Barang");
        btnTerima.addActionListener(e -> terima());
        pnlTombol.add(btnBatal);
        pnlTombol.add(btnTerima);
        pnlBawah.add(pnlTombol, BorderLayout.SOUTH);

        add(pnlBawah, BorderLayout.SOUTH);
        perbaruiTotal();
    }

    private void perbaruiTotal() {
        double total = 0;
        for (int i = 0; i < model.getRowCount(); i++) {
            total += (Double) model.getValueAt(i, 5);
        }
        lblTotal.setText("Rp " + Struk.formatRupiah(total));
    }

    private void terima() {
        if ("UTANG".equals(cmbMetode.getSelectedItem())) {
            try {
                LocalDate.parse(txtJatuhTempo.getText().trim());
            } catch (DateTimeParseException ex) {
                JOptionPane.showMessageDialog(this,
                    "Format jatuh tempo harus yyyy-mm-dd, contoh 2026-12-31",
                    "Format Tanggal Salah", JOptionPane.ERROR_MESSAGE);
                return;
            }
        }
        int total = 0;
        for (int i = 0; i < model.getRowCount(); i++) {
            total += (Integer) model.getValueAt(i, 3);
        }
        if (total <= 0) {
            JOptionPane.showMessageDialog(this,
                "Minimal satu barang harus diterima",
                "Penerimaan Kosong", JOptionPane.WARNING_MESSAGE);
            return;
        }
        diterima = true;
        dispose();
    }

    public boolean isDiterima() {
        return diterima;
    }

    public Map<String, Integer> getJumlahDiterima() {
        Map<String, Integer> hasil = new LinkedHashMap<>();
        for (int i = 0; i < model.getRowCount(); i++) {
            hasil.put((String) model.getValueAt(i, 0), (Integer) model.getValueAt(i, 3));
        }
        return hasil;
    }

    public String getMetodePembayaran() {
        return (String) cmbMetode.getSelectedItem();
    }

    public LocalDate getJatuhTempo() {
        if (!"UTANG".equals(getMetodePembayaran())) {
            return null;
        }
        return LocalDate.parse(txtJatuhTempo.getText().trim());
    }
}