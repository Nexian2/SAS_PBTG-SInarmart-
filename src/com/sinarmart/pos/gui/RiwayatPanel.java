package com.sinarmart.pos.gui;

import com.sinarmart.pos.model.Transaksi;
import com.sinarmart.pos.service.SinkronisasiService;
import com.sinarmart.pos.service.Struk;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Panel Riwayat Transaksi Lokal Kasir.
 * Menampilkan transaksi lunas beserta status sinkronisasinya (Menunggu kirim / Terkirim).
 */
public class RiwayatPanel extends JPanel {
    private final List<Transaksi> daftarTransaksi;
    private final SinkronisasiService syncService;
    private final String folderStruk;
    private final JTable tabelRiwayat;
    private final DefaultTableModel tableModel;
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    public RiwayatPanel(List<Transaksi> daftarTransaksi, SinkronisasiService syncService, String folderStruk) {
        this.daftarTransaksi = daftarTransaksi;
        this.syncService = syncService;
        this.folderStruk = folderStruk;

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        // Header kontrol
        JPanel pnlHeader = new JPanel(new BorderLayout());
        JLabel lblTitle = new JLabel("Riwayat Transaksi Lokal Kasir");
        lblTitle.setFont(new Font("SansSerif", Font.BOLD, 15));
        pnlHeader.add(lblTitle, BorderLayout.WEST);

        JPanel pnlTombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton btnLihatStruk = new JButton("Lihat Struk");
        btnLihatStruk.addActionListener(e -> lihatStrukTerpilih());

        JButton btnKirimUlang = new JButton("Kirim Ulang Antrean");
        btnKirimUlang.addActionListener(e -> {
            int terkirim = syncService.sinkronisasiSekarang();
            perbaruiTabel();
            JOptionPane.showMessageDialog(this, 
                terkirim + " transaksi berhasil dikirim ke server pusat.",
                "Sinkronisasi Antrean", JOptionPane.INFORMATION_MESSAGE);
        });

        JButton btnRefresh = new JButton("Refresh");
        btnRefresh.addActionListener(e -> perbaruiTabel());

        pnlTombol.add(btnLihatStruk);
        pnlTombol.add(btnKirimUlang);
        pnlTombol.add(btnRefresh);
        pnlHeader.add(pnlTombol, BorderLayout.EAST);

        add(pnlHeader, BorderLayout.NORTH);

        // Tabel Riwayat
        String[] columns = {"No Transaksi", "Waktu", "Kasir", "Subtotal", "Diskon", "Total Akhir", "Metode", "Status Kirim"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
        tabelRiwayat = new JTable(tableModel);
        tabelRiwayat.setRowHeight(26);
        tabelRiwayat.setFont(new Font("SansSerif", Font.PLAIN, 12));

        // Custom renderer untuk Status Kirim
        tabelRiwayat.getColumnModel().getColumn(7).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, 
                                                           boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                if ("TERKIRIM".equals(value)) {
                    setForeground(new Color(34, 139, 34)); // Hijau
                    setText("✔ TERKIRIM");
                } else {
                    setForeground(new Color(205, 38, 38)); // Merah
                    setText("⏳ MENUNGGU KIRIM");
                }
                return c;
            }
        });

        JScrollPane scroll = new JScrollPane(tabelRiwayat);
        add(scroll, BorderLayout.CENTER);

        perbaruiTabel();
    }

    public void perbaruiTabel() {
        tableModel.setRowCount(0);
        for (Transaksi t : daftarTransaksi) {
            String metode = t.getPembayaran() != null ? t.getPembayaran().getMetode() : "-";
            tableModel.addRow(new Object[]{
                t.getIdTransaksi(),
                t.getWaktuTransaksi().format(TIME_FMT),
                t.getNamaKasir(),
                "Rp " + Struk.formatRupiah(t.getSubtotal()),
                t.getDiskon() > 0 ? "-Rp " + Struk.formatRupiah(t.getDiskon()) : "Rp 0",
                "Rp " + Struk.formatRupiah(t.getTotalAkhir()),
                metode,
                t.getStatusKirim().name()
            });
        }
    }

    private void lihatStrukTerpilih() {
        int row = tabelRiwayat.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Pilih transaksi terlebih dahulu pada tabel!", "Pemberitahuan", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Transaksi t = daftarTransaksi.get(row);
        Frame parent = (Frame) SwingUtilities.getWindowAncestor(this);
        StrukDialog dialog = new StrukDialog(parent, t, folderStruk);
        dialog.setVisible(true);
    }
}
