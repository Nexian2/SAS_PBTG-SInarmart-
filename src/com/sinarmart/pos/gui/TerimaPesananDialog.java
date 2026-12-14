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
 * Admin mencocokkan jumlah fisik faktur, memisahkan barang baik dan rusak.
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

        setSize(880, 570);
        setLocationRelativeTo(parent);
        setLayout(new BorderLayout(10, 10));
        getContentPane().setBackground(Tema.BG);

        JPanel pnlAtas = Tema.transparan();
        pnlAtas.setLayout(new BoxLayout(pnlAtas, BoxLayout.Y_AXIS));
        pnlAtas.setBorder(new javax.swing.border.EmptyBorder(16, 18, 6, 18));
        JLabel lblInfo = Tema.judul("Pemasok: " + pesanan.getNamaPemasok()
            + "  •  " + pesanan.getIdPesanan(), 15f);
        JLabel lblPetunjuk = Tema.lembut("Cocokkan faktur dengan fisik barang. "
            + "Barang rusak tidak menambah stok jual dan menunggu verifikasi pemilik.", 11f);
        pnlAtas.add(lblInfo);
        pnlAtas.add(Box.createVerticalStrut(4));
        pnlAtas.add(lblPetunjuk);
        add(pnlAtas, BorderLayout.NORTH);

        String[] kolom = {"Kode", "Nama Barang", "Dipesan", "Diterima", "Rusak", "Baik",
            "Harga Beli", "Subtotal"};
        lblTotal = new JLabel("Rp 0");
        model = new DefaultTableModel(kolom, 0) {
            @Override public boolean isCellEditable(int r, int c) { return c == 3 || c == 4; }
            @Override public Class<?> getColumnClass(int c) {
                if (c == 2 || c == 3 || c == 4 || c == 5) return Integer.class;
                if (c == 6 || c == 7) return Double.class;
                return String.class;
            }
            @Override public void setValueAt(Object value, int row, int col) {
                if (col != 3 && col != 4) {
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
                if (col == 3) {
                    int rusak = (Integer) getValueAt(row, 4);
                    if (rusak > qty) {
                        rusak = qty;
                        super.setValueAt(rusak, row, 4);
                    }
                    super.setValueAt(qty, row, 3);
                    super.setValueAt(qty - rusak, row, 5);
                } else {
                    int diterima = (Integer) getValueAt(row, 3);
                    if (qty > diterima) {
                        qty = diterima;
                    }
                    super.setValueAt(qty, row, 4);
                    super.setValueAt(diterima - qty, row, 5);
                }
                double harga = (Double) getValueAt(row, 6);
                super.setValueAt(harga * (Integer) getValueAt(row, 3), row, 7);
                perbaruiTotal();
            }
        };

        for (DetailPesanan d : pesanan.getDaftarDetail()) {
            model.addRow(new Object[]{
                d.getBarang().getKodeBarang(),
                d.getBarang().getNamaBarang(),
                d.getJumlah(),
                d.getJumlah(),
                0,
                d.getJumlah(),
                d.getHargaBeli(),
                d.getHargaBeli() * d.getJumlah()
            });
        }

        JTable tabel = new JTable(model);
        Tema.gayaTabel(tabel);
        tabel.getColumnModel().getColumn(1).setPreferredWidth(190);
        tabel.getColumnModel().getColumn(3).setPreferredWidth(74);
        tabel.getColumnModel().getColumn(4).setPreferredWidth(64);
        JScrollPane scroll = Tema.gulir(tabel);
        scroll.setBorder(new javax.swing.border.EmptyBorder(0, 18, 0, 18));
        add(scroll, BorderLayout.CENTER);

        JPanel pnlBawah = Tema.transparan(new BorderLayout(10, 10));
        pnlBawah.setBorder(new javax.swing.border.EmptyBorder(6, 18, 14, 18));

        Tema.PanelKartu kartuBayar = Tema.kartu(new BorderLayout(10, 8));
        kartuBayar.setBorder(new javax.swing.border.EmptyBorder(12, 14, 12, 14));
        JPanel pnlBayar = Tema.transparan(new GridLayout(2, 4, 10, 6));
        pnlBayar.add(Tema.lembut("Pembayaran", 11f));
        cmbMetode = new JComboBox<>(new String[]{"TUNAI", "UTANG"});
        Tema.gayaCombo(cmbMetode);
        pnlBayar.add(cmbMetode);
        pnlBayar.add(Tema.lembut("Jatuh Tempo (yyyy-mm-dd)", 11f));
        txtJatuhTempo = new JTextField(LocalDate.now().plusDays(30).toString());
        Tema.gayaField(txtJatuhTempo);
        pnlBayar.add(txtJatuhTempo);
        pnlBayar.add(Tema.lembut("Total Diterima", 11f));
        lblTotal.setFont(Tema.font(Font.BOLD, 17f));
        lblTotal.setForeground(Tema.NAVY);
        pnlBayar.add(lblTotal);
        pnlBayar.add(new JLabel(""));
        pnlBayar.add(new JLabel(""));
        kartuBayar.add(pnlBayar, BorderLayout.CENTER);

        JLabel catatan = Tema.lembut("Barang rusak dicatat sebagai penerimaan bermasalah. "
            + "Pemilik memverifikasi sebelum dikembalikan ke pemasok.", 10.5f);
        kartuBayar.add(catatan, BorderLayout.NORTH);
        pnlBawah.add(kartuBayar, BorderLayout.CENTER);

        cmbMetode.addActionListener(e ->
            txtJatuhTempo.setEnabled("UTANG".equals(cmbMetode.getSelectedItem())));

        JPanel pnlTombol = Tema.transparan(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        JButton btnBatal = Tema.tombolGaris("Batal");
        btnBatal.addActionListener(e -> dispose());
        JButton btnTerima = Tema.tombolUtama("Terima Barang");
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
            total += (Double) model.getValueAt(i, 7);
        }
        lblTotal.setText("Rp " + Struk.formatRupiah(total));
    }

    private void terima() {
        if ("UTANG".equals(cmbMetode.getSelectedItem())) {
            try {
                LocalDate tempo = LocalDate.parse(txtJatuhTempo.getText().trim());
                if (tempo.isBefore(LocalDate.now())) {
                    throw new DateTimeParseException("tanggal lampau", txtJatuhTempo.getText(), 0);
                }
            } catch (DateTimeParseException ex) {
                JOptionPane.showMessageDialog(this,
                    "Format jatuh tempo harus yyyy-mm-dd dan tidak sebelum hari ini, contoh 2026-12-31",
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

    public Map<String, Integer> getJumlahRusak() {
        Map<String, Integer> hasil = new LinkedHashMap<>();
        for (int i = 0; i < model.getRowCount(); i++) {
            hasil.put((String) model.getValueAt(i, 0), (Integer) model.getValueAt(i, 4));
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