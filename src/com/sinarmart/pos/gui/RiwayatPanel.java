package com.sinarmart.pos.gui;

import com.sinarmart.pos.model.DetailTransaksi;
import com.sinarmart.pos.model.Transaksi;
import com.sinarmart.pos.service.SinkronisasiService;
import com.sinarmart.pos.service.Struk;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.List;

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

        JPanel pnlHeader = new JPanel(new BorderLayout());
        JLabel lblTitle = new JLabel("Riwayat Transaksi Lokal");
        pnlHeader.add(lblTitle, BorderLayout.WEST);

        JPanel pnlTombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton btnLihatStruk = new JButton("Lihat Struk");
        btnLihatStruk.addActionListener(e -> lihatStrukTerpilih());

        // Aturan 6: tombol ini sengaja disediakan untuk menguji bahwa
        // transaksi lunas tidak boleh diubah/dihapus.
        JButton btnUbah = new JButton("Ubah");
        btnUbah.setToolTipText("Transaksi lunas tidak boleh diubah");
        btnUbah.addActionListener(e -> ubahTransaksiTerpilih());

        JButton btnHapus = new JButton("Hapus");
        btnHapus.setToolTipText("Transaksi lunas tidak boleh dihapus");
        btnHapus.addActionListener(e -> hapusTransaksiTerpilih());

        JButton btnKirimUlang = new JButton("Kirim Antrean");
        btnKirimUlang.addActionListener(e -> {
            int terkirim = syncService.sinkronisasiSekarang();
            perbaruiTabel();
            JOptionPane.showMessageDialog(this, 
                terkirim + " transaksi berhasil dikirim ke server",
                "Sinkronisasi", JOptionPane.INFORMATION_MESSAGE);
        });

        JButton btnRefresh = new JButton("Refresh");
        btnRefresh.addActionListener(e -> perbaruiTabel());

        pnlTombol.add(btnLihatStruk);
        pnlTombol.add(btnUbah);
        pnlTombol.add(btnHapus);
        pnlTombol.add(btnKirimUlang);
        pnlTombol.add(btnRefresh);
        pnlHeader.add(pnlTombol, BorderLayout.EAST);

        add(pnlHeader, BorderLayout.NORTH);

        String[] columns = {"No Transaksi", "Waktu", "Kasir", "Subtotal", "Diskon", "Total Akhir", "Metode", "Status Kirim", "Kunci Unik"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
        tabelRiwayat = new JTable(tableModel);
        tabelRiwayat.setRowHeight(24);
        tabelRiwayat.getColumnModel().getColumn(8).setPreferredWidth(240);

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
                t.getStatusKirim().name(),
                t.getIdempotencyKey()
            });
        }
    }

    private void lihatStrukTerpilih() {
        int row = tabelRiwayat.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Pilih transaksi terlebih dahulu", "Pemberitahuan", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Transaksi t = daftarTransaksi.get(row);
        Frame parent = (Frame) SwingUtilities.getWindowAncestor(this);
        StrukDialog dialog = new StrukDialog(parent, t, folderStruk);
        dialog.setVisible(true);
    }

    private Transaksi transaksiTerpilih() {
        int row = tabelRiwayat.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Pilih transaksi terlebih dahulu",
                "Pemberitahuan", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        if (row >= daftarTransaksi.size()) {
            return null;
        }
        return daftarTransaksi.get(row);
    }

    private void ubahTransaksiTerpilih() {
        Transaksi t = transaksiTerpilih();
        if (t == null) return;
        if (t.getDaftarDetail().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Transaksi tidak memiliki item",
                "Pemberitahuan", JOptionPane.WARNING_MESSAGE);
            return;
        }

        DetailTransaksi d = t.getDaftarDetail().get(0);
        try {
            t.ubahJumlahBarang(d.getBarang().getKodeBarang(), d.getJumlah() + 1);
            perbaruiTabel();
            JOptionPane.showMessageDialog(this, "Perubahan berhasil",
                "Informasi", JOptionPane.INFORMATION_MESSAGE);
        } catch (IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                "Transaksi Lunas - Ditolak", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void hapusTransaksiTerpilih() {
        Transaksi t = transaksiTerpilih();
        if (t == null) return;
        if (t.getDaftarDetail().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Transaksi tidak memiliki item",
                "Pemberitahuan", JOptionPane.WARNING_MESSAGE);
            return;
        }

        DetailTransaksi d = t.getDaftarDetail().get(0);
        try {
            t.hapusBarang(d.getBarang().getKodeBarang());
            perbaruiTabel();
            JOptionPane.showMessageDialog(this, "Penghapusan berhasil",
                "Informasi", JOptionPane.INFORMATION_MESSAGE);
        } catch (IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                "Transaksi Lunas - Ditolak", JOptionPane.ERROR_MESSAGE);
        }
    }
}
