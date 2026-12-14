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
import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Panel retur (P5) untuk kasir dan pemilik. Kasir mengajukan retur dengan
 * syarat struk dan maksimal 2 hari, pemilik menyetujui atau menolak.
 */
public class ReturPanel extends JPanel {
    private static final DateTimeFormatter TGL_WAKTU =
        DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final List<Transaksi> daftarTransaksi;
    private final List<Barang> daftarBarang;
    private final List<Retur> daftarRetur;
    private final Peran peran;
    private final String namaKasir;
    private final String folderStruk;
    private final Runnable onBerubah;

    private DefaultTableModel modelTransaksi;
    private DefaultTableModel modelRetur;
    private JTable tabelTransaksi;
    private JTable tabelRetur;

    public ReturPanel(List<Transaksi> daftarTransaksi, List<Barang> daftarBarang,
                      List<Retur> daftarRetur, Peran peran, String namaKasir,
                      String folderStruk, Runnable onBerubah) {
        this.daftarTransaksi = daftarTransaksi;
        this.daftarBarang = daftarBarang;
        this.daftarRetur = daftarRetur;
        this.peran = peran;
        this.namaKasir = namaKasir;
        this.folderStruk = folderStruk;
        this.onBerubah = onBerubah;

        setLayout(new GridLayout(1, 2, 16, 0));
        setBackground(Tema.BG);
        add(buatPanelTransaksi());
        add(buatPanelRetur());

        perbaruiTabel();
    }

    private JPanel buatPanelTransaksi() {
        Tema.PanelKartu pnl = Tema.kartu(new BorderLayout(0, 10));
        pnl.setBorder(new javax.swing.border.EmptyBorder(18, 20, 18, 20));

        JPanel kepala = Tema.transparan();
        kepala.setLayout(new BoxLayout(kepala, BoxLayout.Y_AXIS));
        kepala.add(Tema.judul("Transaksi yang Dapat Diretur", 14.5f));
        kepala.add(Box.createVerticalStrut(3));
        kepala.add(Tema.lembut("Hanya transaksi lunas, memiliki struk, dan maksimal 2 hari.", 10.5f));
        pnl.add(kepala, BorderLayout.NORTH);

        modelTransaksi = new DefaultTableModel(new String[]{
            "No Transaksi", "Waktu", "Kasir", "Total", "Struk"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tabelTransaksi = new JTable(modelTransaksi);
        Tema.gayaTabel(tabelTransaksi);
        tabelTransaksi.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabelTransaksi.getColumnModel().getColumn(0).setPreferredWidth(135);
        tabelTransaksi.getColumnModel().getColumn(1).setPreferredWidth(95);
        pnl.add(Tema.gulir(tabelTransaksi), BorderLayout.CENTER);

        JPanel pnlBawah = Tema.transparan(new BorderLayout(8, 0));
        JLabel lblInfo = Tema.lembut("Retur hari ke-3 atau tanpa struk akan ditolak.", 10.5f);
        pnlBawah.add(lblInfo, BorderLayout.CENTER);
        JButton btnAjukan = Tema.tombolUtama("Ajukan Retur");
        btnAjukan.addActionListener(e -> ajukanRetur());
        pnlBawah.add(btnAjukan, BorderLayout.EAST);
        pnl.add(pnlBawah, BorderLayout.SOUTH);
        return pnl;
    }

    private JPanel buatPanelRetur() {
        Tema.PanelKartu pnl = Tema.kartu(new BorderLayout(0, 10));
        pnl.setBorder(new javax.swing.border.EmptyBorder(18, 20, 18, 20));

        JPanel kepala = Tema.transparan();
        kepala.setLayout(new BoxLayout(kepala, BoxLayout.Y_AXIS));
        kepala.add(Tema.judul("Daftar Retur", 14.5f));
        kepala.add(Box.createVerticalStrut(3));
        kepala.add(Tema.lembut("Barang baik kembali ke stok; barang rusak dicatat sebagai kerugian.", 10.5f));
        pnl.add(kepala, BorderLayout.NORTH);

        modelRetur = new DefaultTableModel(new String[]{
            "ID Retur", "Transaksi", "Waktu", "Total", "Kerugian", "Status", "Alasan"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tabelRetur = new JTable(modelRetur);
        Tema.gayaTabel(tabelRetur);
        tabelRetur.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabelRetur.getColumnModel().getColumn(0).setPreferredWidth(95);
        tabelRetur.getColumnModel().getColumn(1).setPreferredWidth(125);
        tabelRetur.getColumnModel().getColumn(2).setPreferredWidth(90);
        tabelRetur.getColumnModel().getColumn(3).setPreferredWidth(90);
        pnl.add(Tema.gulir(tabelRetur), BorderLayout.CENTER);

        JPanel pnlTombol = Tema.transparan(new FlowLayout(FlowLayout.RIGHT, 7, 0));
        JButton btnDetail = Tema.tombolGaris("Lihat Detail");
        btnDetail.addActionListener(e -> lihatDetail());
        pnlTombol.add(btnDetail);

        if (peran == Peran.PEMILIK) {
            JButton btnSetujui = Tema.tombolLembut("Setujui");
            btnSetujui.addActionListener(e -> setujui());
            JButton btnTolak = Tema.tombolGaris("Tolak");
            btnTolak.addActionListener(e -> tolak());
            pnlTombol.add(btnSetujui);
            pnlTombol.add(btnTolak);
        }

        JButton btnRefresh = Tema.tombolGaris("Refresh");
        btnRefresh.addActionListener(e -> perbaruiTabel());
        pnlTombol.add(btnRefresh);
        pnl.add(pnlTombol, BorderLayout.SOUTH);
        return pnl;
    }

    private boolean strukTersedia(Transaksi t) {
        if (folderStruk == null) return true;
        return new File(folderStruk, t.getIdTransaksi() + ".txt").exists();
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
                "Rp " + Struk.formatRupiah(t.getTotalAkhir()),
                strukTersedia(t) ? "Ada" : "Tidak ada"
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
        int modelRow = tabelTransaksi.convertRowIndexToModel(row);
        String id = (String) modelTransaksi.getValueAt(modelRow, 0);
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
        int modelRow = tabelRetur.convertRowIndexToModel(row);
        String id = (String) modelRetur.getValueAt(modelRow, 0);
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
        if (!strukTersedia(transaksi)) {
            JOptionPane.showMessageDialog(this,
                "Struk transaksi tidak ditemukan. Retur tanpa struk tidak dapat diproses.",
                "Struk Tidak Ditemukan", JOptionPane.ERROR_MESSAGE);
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
            if (onBerubah != null) onBerubah.run();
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
        area.setFont(Tema.font(12f));
        JOptionPane.showMessageDialog(this, new JScrollPane(area),
            "Detail Retur", JOptionPane.INFORMATION_MESSAGE);
    }
}