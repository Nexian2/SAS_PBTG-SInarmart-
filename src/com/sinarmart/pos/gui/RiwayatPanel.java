package com.sinarmart.pos.gui;

import com.sinarmart.pos.model.DetailTransaksi;
import com.sinarmart.pos.model.Transaksi;
import com.sinarmart.pos.service.DatabaseLokal;
import com.sinarmart.pos.service.SinkronisasiService;
import com.sinarmart.pos.service.Struk;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Riwayat transaksi lokal: melihat struk, mengirim antrean, dan menguji
 * aturan bahwa transaksi lunas tidak dapat diubah atau dihapus.
 */
public class RiwayatPanel extends JPanel {
    private final List<Transaksi> daftarTransaksi;
    private final SinkronisasiService syncService;
    private final String folderStruk;
    private final JTable tabelRiwayat;
    private final DefaultTableModel tableModel;
    private Runnable aksiBerubah;
    private static final DateTimeFormatter TIME_FMT =
        DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    public RiwayatPanel(List<Transaksi> daftarTransaksi, SinkronisasiService syncService,
                        String folderStruk) {
        this.daftarTransaksi = daftarTransaksi;
        this.syncService = syncService;
        this.folderStruk = folderStruk;

        setLayout(new BorderLayout(10, 10));
        setBackground(Tema.BG);

        Tema.PanelKartu kartu = Tema.kartu(new BorderLayout(0, 10));
        kartu.setBorder(new javax.swing.border.EmptyBorder(18, 20, 18, 20));

        JPanel kepala = Tema.transparan(new BorderLayout());
        JPanel teks = Tema.transparan();
        teks.setLayout(new BoxLayout(teks, BoxLayout.Y_AXIS));
        teks.add(Tema.judul("Riwayat Transaksi", 15f));
        teks.add(Box.createVerticalStrut(3));
        teks.add(Tema.lembut("Transaksi lunas bersifat permanen. Koreksi hanya melalui retur.", 11f));
        kepala.add(teks, BorderLayout.WEST);

        JPanel pnlTombol = Tema.transparan(new FlowLayout(FlowLayout.RIGHT, 7, 0));
        JButton btnLihatStruk = Tema.tombolLembut("Lihat Struk");
        btnLihatStruk.addActionListener(e -> lihatStrukTerpilih());

        JButton btnUbah = Tema.tombolGaris("Ubah");
        btnUbah.setToolTipText("Transaksi lunas tidak boleh diubah");
        btnUbah.setEnabled(false);

        JButton btnHapus = Tema.tombolGaris("Hapus");
        btnHapus.setToolTipText("Transaksi lunas tidak boleh dihapus");
        btnHapus.setEnabled(false);

        JButton btnKirimUlang = Tema.tombolGaris("Kirim Antrean");
        btnKirimUlang.addActionListener(e -> {
            int terkirim = syncService.sinkronisasiSekarang();
            perbaruiTabel();
            JOptionPane.showMessageDialog(this,
                terkirim + " transaksi berhasil dikirim ke server",
                "Sinkronisasi", JOptionPane.INFORMATION_MESSAGE);
        });

        JButton btnTandaiDuplikat = Tema.tombolLembut("Tandai Diduga Duplikat");
        btnTandaiDuplikat.setToolTipText(
            "Catat alasan dugaan duplikat tanpa mengubah atau menghapus transaksi lunas");
        btnTandaiDuplikat.addActionListener(e -> tandaiDuplikat());

        JButton btnJejak = Tema.tombolGaris("Jejak Audit");
        btnJejak.addActionListener(e -> lihatJejakAudit());

        JButton btnRefresh = Tema.tombolGaris("Refresh");
        btnRefresh.addActionListener(e -> perbaruiTabel());

        pnlTombol.add(btnLihatStruk);
        pnlTombol.add(btnUbah);
        pnlTombol.add(btnHapus);
        pnlTombol.add(btnTandaiDuplikat);
        pnlTombol.add(btnJejak);
        pnlTombol.add(btnKirimUlang);
        pnlTombol.add(btnRefresh);
        kepala.add(pnlTombol, BorderLayout.EAST);
        kartu.add(kepala, BorderLayout.NORTH);

        String[] columns = {"No Transaksi", "Waktu", "Kasir", "Subtotal", "Diskon",
            "Total Akhir", "Metode", "Status Kirim", "Penandaan", "Alasan"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
        tabelRiwayat = new JTable(tableModel);
        Tema.gayaTabel(tabelRiwayat);
        tabelRiwayat.getColumnModel().getColumn(0).setPreferredWidth(130);
        tabelRiwayat.getColumnModel().getColumn(1).setPreferredWidth(135);
        tabelRiwayat.getColumnModel().getColumn(8).setPreferredWidth(130);
        tabelRiwayat.getColumnModel().getColumn(9).setPreferredWidth(180);
        kartu.add(Tema.gulir(tabelRiwayat), BorderLayout.CENTER);
        add(kartu, BorderLayout.CENTER);

        perbaruiTabel();
    }

    public void setAksiBerubah(Runnable aksiBerubah) {
        this.aksiBerubah = aksiBerubah;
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
                t.getStatusKirim().name().replace('_', ' '),
                t.isDidugaDuplikat() ? "DIDUGA DUPLIKAT" : "-",
                t.isDidugaDuplikat() ? t.getAlasanDuplikat() : "-"
            });
        }
    }

    /**
     * Bukti Kejadian 2: penandaan "diduga duplikat" disertai alasan dan jejak
     * perubahan. Nominal transaksi lunas tidak diubah dan transaksi tidak
     * dihapus, sesuai Aturan 6.
     */
    private void tandaiDuplikat() {
        Transaksi t = transaksiTerpilih();
        if (t == null) return;
        if (t.isDidugaDuplikat()) {
            int lanjut = JOptionPane.showConfirmDialog(this,
                "Transaksi ini sudah ditandai diduga duplikat.\n"
                + "Tambahkan catatan audit baru?", "Sudah Ditandai",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (lanjut != JOptionPane.YES_OPTION) {
                return;
            }
        }
        String alasan = JOptionPane.showInputDialog(this,
            "Alasan dugaan duplikat (mis. rincian sama, selisih ±1 menit):",
            "Tandai Diduga Duplikat", JOptionPane.WARNING_MESSAGE);
        if (alasan == null) {
            return;
        }
        if (alasan.trim().isEmpty()) {
            JOptionPane.showMessageDialog(this,
                "Alasan wajib diisi agar penandaan masuk jejak perubahan.",
                "Alasan Kosong", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            t.tandaiDidugaDuplikat(alasan, t.getNamaKasir());
            DatabaseLokal.simpanTandaDuplikat(t);
            perbaruiTabel();
            if (aksiBerubah != null) aksiBerubah.run();
            JOptionPane.showMessageDialog(this,
                "Transaksi " + t.getIdTransaksi() + " ditandai \"diduga duplikat\".\n"
                + "Alasan dan waktu pencatatan tersimpan pada jejak audit. "
                + "Nominal transaksi tidak diubah.",
                "Penandaan Berhasil", JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                "Penandaan Ditolak", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void lihatJejakAudit() {
        Transaksi t = transaksiTerpilih();
        if (t == null) return;
        String isi = t.isDidugaDuplikat()
            ? "Transaksi: " + t.getIdTransaksi() + "\n"
                + "Status: DIDUGA DUPLIKAT\n"
                + "Alasan: " + t.getAlasanDuplikat() + "\n\n"
                + "Jejak perubahan:\n" + t.getJejakDuplikat()
            : "Transaksi " + t.getIdTransaksi() + " belum memiliki penandaan duplikat.";
        JTextArea area = new JTextArea(isi, 10, 56);
        area.setEditable(false);
        area.setFont(Tema.font(Font.PLAIN, 12f));
        JOptionPane.showMessageDialog(this, new JScrollPane(area),
            "Jejak Audit Penandaan", JOptionPane.INFORMATION_MESSAGE);
    }

    private void lihatStrukTerpilih() {
        Transaksi t = transaksiTerpilih();
        if (t == null) return;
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
        int modelRow = tabelRiwayat.convertRowIndexToModel(row);
        if (modelRow < 0 || modelRow >= daftarTransaksi.size()) {
            return null;
        }
        return daftarTransaksi.get(modelRow);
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
            if (aksiBerubah != null) aksiBerubah.run();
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
            if (aksiBerubah != null) aksiBerubah.run();
            JOptionPane.showMessageDialog(this, "Penghapusan berhasil",
                "Informasi", JOptionPane.INFORMATION_MESSAGE);
        } catch (IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                "Transaksi Lunas - Ditolak", JOptionPane.ERROR_MESSAGE);
        }
    }
}