package com.sinarmart.pos.gui;

import com.sinarmart.pos.model.Barang;
import com.sinarmart.pos.model.DetailRetur;
import com.sinarmart.pos.model.Peran;
import com.sinarmart.pos.model.Retur;
import com.sinarmart.pos.model.Transaksi;
import com.sinarmart.pos.service.ReturService;
import com.sinarmart.pos.service.Struk;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Panel retur (P5) untuk kasir dan pemilik. Kasir mengajukan retur,
 * pemilik menyetujui atau menolak.
 */
public class ReturPanel extends JPanel {
    private static final DateTimeFormatter TGL_WAKTU = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final List<Transaksi> daftarTransaksi;
    private final List<Barang> daftarBarang;
    private final List<Retur> daftarRetur;
    private final Peran peran;
    private final String namaKasir;
    private final Runnable onBerubah;

    private DefaultTableModel modelTransaksi;
    private DefaultTableModel modelRetur;
    private JTable tabelTransaksi;
    private JTable tabelRetur;

    public ReturPanel(List<Transaksi> daftarTransaksi, List<Barang> daftarBarang,
                      List<Retur> daftarRetur, Peran peran, String namaKasir,
                      Runnable onBerubah) {
        this.daftarTransaksi = daftarTransaksi;
        this.daftarBarang = daftarBarang;
        this.daftarRetur = daftarRetur;
        this.peran = peran;
        this.namaKasir = namaKasir;
        this.onBerubah = onBerubah;

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
            buatPanelTransaksi(), buatPanelRetur());
        split.setResizeWeight(0.45);
        add(split, BorderLayout.CENTER);

        perbaruiTabel();
    }

    private JPanel buatPanelTransaksi() {
        JPanel pnl = new JPanel(new BorderLayout(8, 8));
        pnl.setBorder(BorderFactory.createTitledBorder("Transaksi yang Dapat Diretur"));

        modelTransaksi = new DefaultTableModel(new String[]{
            "No Transaksi", "Waktu", "Kasir", "Total"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tabelTransaksi = new JTable(modelTransaksi);
        tabelTransaksi.setRowHeight(24);
        tabelTransaksi.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        pnl.add(new JScrollPane(tabelTransaksi), BorderLayout.CENTER);

        JPanel pnlBawah = new JPanel(new BorderLayout(8, 0));
        JLabel lblInfo = new JLabel("Maksimal 2 hari setelah pembelian.");
        lblInfo.setForeground(new Color(120, 130, 140));
        pnlBawah.add(lblInfo, BorderLayout.CENTER);
        JButton btnAjukan = new JButton("Ajukan Retur");
        btnAjukan.addActionListener(e -> ajukanRetur());
        pnlBawah.add(btnAjukan, BorderLayout.EAST);
        pnl.add(pnlBawah, BorderLayout.SOUTH);
        return pnl;
    }

    private JPanel buatPanelRetur() {
        JPanel pnl = new JPanel(new BorderLayout(8, 8));
        pnl.setBorder(BorderFactory.createTitledBorder("Daftar Retur"));

        modelRetur = new DefaultTableModel(new String[]{
            "ID Retur", "Transaksi", "Waktu", "Total Kembali", "Kerugian", "Status", "Alasan"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tabelRetur = new JTable(modelRetur);
        tabelRetur.setRowHeight(24);
        tabelRetur.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        pnl.add(new JScrollPane(tabelRetur), BorderLayout.CENTER);

        JPanel pnlTombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton btnDetail = new JButton("Lihat Detail");
        btnDetail.addActionListener(e -> lihatDetail());
        pnlTombol.add(btnDetail);

        if (peran == Peran.PEMILIK) {
            JButton btnSetujui = new JButton("Setujui");
            btnSetujui.addActionListener(e -> setujui());
            JButton btnTolak = new JButton("Tolak");
            btnTolak.addActionListener(e -> tolak());
            pnlTombol.add(btnSetujui);
            pnlTombol.add(btnTolak);
        }

        JButton btnRefresh = new JButton("Refresh");
        btnRefresh.addActionListener(e -> perbaruiTabel());
        pnlTombol.add(btnRefresh);
        pnl.add(pnlTombol, BorderLayout.SOUTH);
        return pnl;
    }

    public void perbaruiTabel() {
        modelTransaksi.setRowCount(0);
        LocalDate hariIni = LocalDate.now();
        for (Transaksi t : daftarTransaksi) {
            if (!t.isLunas()) continue;
            long umur = ChronoUnit.DAYS.between(t.getWaktuTransaksi().toLocalDate(), hariIni);
            if (umur > ReturService.BATAS_HARI) continue;
            modelTransaksi.addRow(new Object[]{
                t.getIdTransaksi(),
                t.getWaktuTransaksi().format(TGL_WAKTU),
                t.getNamaKasir(),
                "Rp " + Struk.formatRupiah(t.getTotalAkhir())
            });
        }

        modelRetur.setRowCount(0);
        for (Retur r : daftarRetur) {
            modelRetur.addRow(new Object[]{
                r.getIdRetur(),
                r.getIdTransaksi(),
                r.getWaktu().format(TGL_WAKTU),
                "Rp " + Struk.formatRupiah(r.getTotalKembali()),
                "Rp " + Struk.formatRupiah(r.getKerugian()),
                r.getStatus().name(),
                r.getAlasan()
            });
        }
    }

    private Transaksi transaksiTerpilih() {
        int row = tabelTransaksi.getSelectedRow();
        if (row == -1) {
            return null;
        }
        String id = (String) modelTransaksi.getValueAt(row, 0);
        for (Transaksi t : daftarTransaksi) {
            if (t.getIdTransaksi().equals(id)) {
                return t;
            }
        }
        return null;
    }

    private Retur returTerpilih() {
        int row = tabelRetur.getSelectedRow();
        if (row == -1) {
            return null;
        }
        String id = (String) modelRetur.getValueAt(row, 0);
        for (Retur r : daftarRetur) {
            if (r.getIdRetur().equals(id)) {
                return r;
            }
        }
        return null;
    }

    private void ajukanRetur() {
        Transaksi transaksi = transaksiTerpilih();
        if (transaksi == null) {
            JOptionPane.showMessageDialog(this, "Pilih transaksi terlebih dahulu",
                "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Frame parent = (Frame) SwingUtilities.getWindowAncestor(this);
        ReturDialog dialog = new ReturDialog(parent, transaksi, daftarRetur);
        dialog.setVisible(true);
        if (!dialog.isDiajukan()) {
            return;
        }
        try {
            Retur retur = ReturService.ajukan(transaksi, dialog.getDetailRetur(),
                namaKasir, dialog.getAlasan(), daftarRetur);
            perbaruiTabel();
            if (onBerubah != null) onBerubah.run();
            JOptionPane.showMessageDialog(this,
                "Retur " + retur.getIdRetur() + " diajukan dan menunggu persetujuan pemilik.\n"
                + "Total kembali: Rp " + Struk.formatRupiah(retur.getTotalKembali()),
                "Retur Diajukan", JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                "Retur Ditolak", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void setujui() {
        Retur retur = returTerpilih();
        if (retur == null) {
            JOptionPane.showMessageDialog(this, "Pilih retur terlebih dahulu",
                "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int jawab = JOptionPane.showConfirmDialog(this,
            "Setujui retur " + retur.getIdRetur() + "?\n"
            + "Barang baik akan dikembalikan ke stok dan kerugian dicatat.",
            "Setujui Retur", JOptionPane.YES_NO_OPTION);
        if (jawab != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            ReturService.setujui(retur, daftarBarang, daftarRetur);
            perbaruiTabel();
            if (onBerubah != null) onBerubah.run();
            JOptionPane.showMessageDialog(this,
                "Retur disetujui. Stok barang baik telah ditambah.",
                "Retur Disetujui", JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                "Gagal Menyetujui Retur", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void tolak() {
        Retur retur = returTerpilih();
        if (retur == null) {
            JOptionPane.showMessageDialog(this, "Pilih retur terlebih dahulu",
                "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int jawab = JOptionPane.showConfirmDialog(this,
            "Tolak retur " + retur.getIdRetur() + "?",
            "Tolak Retur", JOptionPane.YES_NO_OPTION);
        if (jawab != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            ReturService.tolak(retur, daftarRetur);
            perbaruiTabel();
            JOptionPane.showMessageDialog(this, "Retur ditolak",
                "Retur Ditolak", JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                "Gagal Menolak Retur", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void lihatDetail() {
        Retur retur = returTerpilih();
        if (retur == null) {
            JOptionPane.showMessageDialog(this, "Pilih retur terlebih dahulu",
                "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Retur: ").append(retur.getIdRetur()).append("\n");
        sb.append("Transaksi: ").append(retur.getIdTransaksi()).append("\n");
        sb.append("Status: ").append(retur.getStatus().name()).append("\n");
        sb.append("Alasan: ").append(retur.getAlasan()).append("\n\n");
        for (DetailRetur d : retur.getDaftarDetail()) {
            sb.append(d.getBarang().getKodeBarang()).append(" - ")
              .append(d.getBarang().getNamaBarang())
              .append(" | ").append(d.getJumlah())
              .append(" | ").append(d.getKondisi().name())
              .append(" | Rp ").append(Struk.formatRupiah(d.getSubtotal()))
              .append("\n");
        }
        sb.append("\nTotal kembali: Rp ").append(Struk.formatRupiah(retur.getTotalKembali()));
        sb.append("\nKerugian: Rp ").append(Struk.formatRupiah(retur.getKerugian()));
        JTextArea area = new JTextArea(sb.toString(), 12, 46);
        area.setEditable(false);
        JOptionPane.showMessageDialog(this, new JScrollPane(area),
            "Detail Retur", JOptionPane.INFORMATION_MESSAGE);
    }
}