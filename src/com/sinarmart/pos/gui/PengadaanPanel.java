package com.sinarmart.pos.gui;

import com.sinarmart.pos.model.Barang;
import com.sinarmart.pos.model.DetailPesanan;
import com.sinarmart.pos.model.Pemasok;
import com.sinarmart.pos.model.PesananPembelian;
import com.sinarmart.pos.service.PengadaanService;
import com.sinarmart.pos.service.Struk;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Panel pengadaan barang (P2) untuk admin gudang dan pemilik:
 * stok menipis, pesanan ke pemasok, penerimaan barang, dan utang dagang.
 */
public class PengadaanPanel extends JPanel {
    private static final DateTimeFormatter TGL_WAKTU = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter TGL = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final List<Barang> daftarBarang;
    private final List<Pemasok> daftarPemasok;
    private final List<PesananPembelian> daftarPesanan;
    private final Runnable onBerubah;

    private final JComboBox<Pemasok> cmbPemasok;
    private final DefaultTableModel modelStok;
    private final DefaultTableModel modelPesanan;
    private final JTable tabelStok;
    private final JTable tabelPesanan;
    private final JTabbedPane tabIntern;

    public PengadaanPanel(List<Barang> daftarBarang, List<Pemasok> daftarPemasok,
                          List<PesananPembelian> daftarPesanan, Runnable onBerubah) {
        this.daftarBarang = daftarBarang;
        this.daftarPemasok = daftarPemasok;
        this.daftarPesanan = daftarPesanan;
        this.onBerubah = onBerubah;

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        cmbPemasok = new JComboBox<>();
        modelStok = new DefaultTableModel(new String[]{
            "Kode", "Nama Barang", "Stok", "Stok Min", "Saran Pesan", "Harga Beli", "Status Pesanan"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tabelStok = new JTable(modelStok);
        tabelStok.setRowHeight(24);

        modelPesanan = new DefaultTableModel(new String[]{
            "ID Pesanan", "Pemasok", "Tanggal", "Total", "Status", "Pembayaran",
            "Jatuh Tempo", "Status Bayar"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tabelPesanan = new JTable(modelPesanan);
        tabelPesanan.setRowHeight(24);

        tabIntern = new JTabbedPane();
        tabIntern.addTab("Stok Menipis", buatPanelStok());
        tabIntern.addTab("Pesanan Pembelian", buatPanelPesanan());
        add(tabIntern, BorderLayout.CENTER);

        perbaruiSemua();
    }

    private JPanel buatPanelStok() {
        JPanel pnl = new JPanel(new BorderLayout(8, 8));
        pnl.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JPanel pnlAtas = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        pnlAtas.add(new JLabel("Pemasok:"));
        pnlAtas.add(cmbPemasok);
        JButton btnPemasok = new JButton("Kelola Pemasok...");
        btnPemasok.addActionListener(e -> {
            Frame parent = (Frame) SwingUtilities.getWindowAncestor(this);
            PemasokDialog dialog = new PemasokDialog(parent, daftarPemasok, this::perbaruiSemua);
            dialog.setVisible(true);
        });
        pnlAtas.add(btnPemasok);
        JButton btnRefresh = new JButton("Refresh");
        btnRefresh.addActionListener(e -> perbaruiSemua());
        pnlAtas.add(btnRefresh);
        pnl.add(pnlAtas, BorderLayout.NORTH);

        pnl.add(new JScrollPane(tabelStok), BorderLayout.CENTER);

        JPanel pnlBawah = new JPanel(new BorderLayout(8, 0));
        JLabel lblInfo = new JLabel("Barang dengan stok di bawah batas minimum "
            + "dapat dijadikan pesanan ke pemasok.");
        lblInfo.setForeground(new Color(120, 130, 140));
        pnlBawah.add(lblInfo, BorderLayout.CENTER);

        JButton btnBuat = new JButton("Buat Pesanan dari Stok Menipis");
        btnBuat.addActionListener(e -> buatPesanan());
        pnlBawah.add(btnBuat, BorderLayout.EAST);
        pnl.add(pnlBawah, BorderLayout.SOUTH);
        return pnl;
    }

    private JPanel buatPanelPesanan() {
        JPanel pnl = new JPanel(new BorderLayout(8, 8));
        pnl.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        pnl.add(new JScrollPane(tabelPesanan), BorderLayout.CENTER);

        JPanel pnlTombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton btnPesan = new JButton("Pesan");
        btnPesan.addActionListener(e -> pesan());
        JButton btnTerima = new JButton("Terima Barang");
        btnTerima.addActionListener(e -> terimaBarang());
        JButton btnBayar = new JButton("Bayar Utang");
        btnBayar.addActionListener(e -> bayarUtang());
        JButton btnBatal = new JButton("Batalkan");
        btnBatal.addActionListener(e -> batalkan());
        JButton btnDetail = new JButton("Lihat Detail");
        btnDetail.addActionListener(e -> lihatDetail());

        pnlTombol.add(btnDetail);
        pnlTombol.add(btnPesan);
        pnlTombol.add(btnTerima);
        pnlTombol.add(btnBayar);
        pnlTombol.add(btnBatal);
        pnl.add(pnlTombol, BorderLayout.SOUTH);
        return pnl;
    }

    public void perbaruiSemua() {
        perbaruiPemasok();
        perbaruiTabelStok();
        perbaruiTabelPesanan();
    }

    private void perbaruiPemasok() {
        Pemasok terpilih = (Pemasok) cmbPemasok.getSelectedItem();
        cmbPemasok.removeAllItems();
        for (Pemasok p : daftarPemasok) {
            if (p.isAktif()) {
                cmbPemasok.addItem(p);
            }
        }
        if (terpilih != null) {
            for (int i = 0; i < cmbPemasok.getItemCount(); i++) {
                if (cmbPemasok.getItemAt(i).getIdPemasok().equals(terpilih.getIdPemasok())) {
                    cmbPemasok.setSelectedIndex(i);
                    break;
                }
            }
        }
    }

    private void perbaruiTabelStok() {
        Set<String> sudahDipesan = kodePadaPesananTerbuka();
        modelStok.setRowCount(0);
        for (Barang b : daftarBarang) {
            if (!b.isAktif() || !b.isStokMenipis()) {
                continue;
            }
            int saran = Math.max(1, b.getStokMinimum() - b.getStok());
            modelStok.addRow(new Object[]{
                b.getKodeBarang(),
                b.getNamaBarang(),
                b.getStok(),
                b.getStokMinimum(),
                saran,
                "Rp " + Struk.formatRupiah(b.getHargaBeli()),
                sudahDipesan.contains(b.getKodeBarang()) ? "Sudah dipesan" : "-"
            });
        }
    }

    private Set<String> kodePadaPesananTerbuka() {
        Set<String> hasil = new HashSet<>();
        for (PesananPembelian p : daftarPesanan) {
            if (p.getStatus() == PesananPembelian.Status.DRAFT
                || p.getStatus() == PesananPembelian.Status.DIPESAN) {
                for (DetailPesanan d : p.getDaftarDetail()) {
                    hasil.add(d.getBarang().getKodeBarang());
                }
            }
        }
        return hasil;
    }

    private void perbaruiTabelPesanan() {
        modelPesanan.setRowCount(0);
        for (PesananPembelian p : daftarPesanan) {
            String pembayaran = p.getMetodePembayaran() == null ? "-" : p.getMetodePembayaran();
            String jatuhTempo = p.getJatuhTempo() == null ? "-" : p.getJatuhTempo().format(TGL);
            String statusBayar;
            if (p.getStatus() != PesananPembelian.Status.DITERIMA) {
                statusBayar = "-";
            } else if ("TUNAI".equalsIgnoreCase(p.getMetodePembayaran())) {
                statusBayar = "Lunas (Tunai)";
            } else {
                statusBayar = p.isDibayar() ? "Lunas" : "Belum Dibayar";
                if (p.isTerlambat()) {
                    statusBayar += " (Terlambat)";
                }
            }
            modelPesanan.addRow(new Object[]{
                p.getIdPesanan(),
                p.getNamaPemasok(),
                p.getWaktuPesanan().format(TGL_WAKTU),
                "Rp " + Struk.formatRupiah(p.getTotal()),
                p.getStatus().name(),
                pembayaran,
                jatuhTempo,
                statusBayar
            });
        }
    }

    private PesananPembelian pesananTerpilih() {
        int row = tabelPesanan.getSelectedRow();
        if (row == -1) {
            return null;
        }
        String id = (String) modelPesanan.getValueAt(row, 0);
        for (PesananPembelian p : daftarPesanan) {
            if (p.getIdPesanan().equals(id)) {
                return p;
            }
        }
        return null;
    }

    private void buatPesanan() {
        Pemasok pemasok = (Pemasok) cmbPemasok.getSelectedItem();
        try {
            PesananPembelian pesanan = PengadaanService.buatPesananStokMenipis(
                daftarBarang, daftarPesanan, pemasok);
            perbaruiSemua();
            tabIntern.setSelectedIndex(1);
            JOptionPane.showMessageDialog(this,
                "Pesanan " + pesanan.getIdPesanan() + " dibuat untuk "
                + pemasok.getNama() + ".",
                "Pesanan Dibuat", JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                "Pesanan Ditolak", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void pesan() {
        PesananPembelian pesanan = pesananTerpilih();
        try {
            PengadaanService.pesan(pesanan, daftarPesanan);
            perbaruiSemua();
            JOptionPane.showMessageDialog(this,
                "Pesanan " + pesanan.getIdPesanan() + " dikirim ke pemasok",
                "Pesanan Dikirim", JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                "Pesanan Ditolak", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void terimaBarang() {
        PesananPembelian pesanan = pesananTerpilih();
        if (pesanan == null) {
            JOptionPane.showMessageDialog(this, "Pilih pesanan terlebih dahulu",
                "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (pesanan.getStatus() != PesananPembelian.Status.DIPESAN) {
            JOptionPane.showMessageDialog(this,
                "Barang hanya dapat diterima pada pesanan berstatus DIPESAN",
                "Penerimaan Ditolak", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Frame parent = (Frame) SwingUtilities.getWindowAncestor(this);
        TerimaPesananDialog dialog = new TerimaPesananDialog(parent, pesanan);
        dialog.setVisible(true);
        if (!dialog.isDiterima()) {
            return;
        }

        try {
            Map<String, Integer> jumlah = dialog.getJumlahDiterima();
            PengadaanService.terima(pesanan, daftarBarang, daftarPesanan, jumlah,
                dialog.getMetodePembayaran(), dialog.getJatuhTempo());
            perbaruiSemua();
            if (onBerubah != null) onBerubah.run();
            JOptionPane.showMessageDialog(this,
                "Barang diterima dan stok telah diperbarui.",
                "Penerimaan Berhasil", JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                "Penerimaan Ditolak", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void bayarUtang() {
        PesananPembelian pesanan = pesananTerpilih();
        if (pesanan == null) {
            JOptionPane.showMessageDialog(this, "Pilih pesanan terlebih dahulu",
                "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int jawab = JOptionPane.showConfirmDialog(this,
            "Tandai utang pesanan " + pesanan.getIdPesanan() + " sebagai lunas?",
            "Bayar Utang", JOptionPane.YES_NO_OPTION);
        if (jawab != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            PengadaanService.bayarUtang(pesanan, daftarPesanan);
            perbaruiSemua();
            JOptionPane.showMessageDialog(this, "Utang ditandai lunas",
                "Pembayaran Utang", JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                "Pembayaran Ditolak", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void batalkan() {
        PesananPembelian pesanan = pesananTerpilih();
        if (pesanan == null) {
            JOptionPane.showMessageDialog(this, "Pilih pesanan terlebih dahulu",
                "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int jawab = JOptionPane.showConfirmDialog(this,
            "Batalkan pesanan " + pesanan.getIdPesanan() + "?",
            "Batalkan Pesanan", JOptionPane.YES_NO_OPTION);
        if (jawab != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            PengadaanService.batalkan(pesanan, daftarPesanan);
            perbaruiSemua();
            JOptionPane.showMessageDialog(this, "Pesanan dibatalkan",
                "Pesanan Dibatalkan", JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                "Pembatalan Ditolak", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void lihatDetail() {
        PesananPembelian pesanan = pesananTerpilih();
        if (pesanan == null) {
            JOptionPane.showMessageDialog(this, "Pilih pesanan terlebih dahulu",
                "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Pesanan: ").append(pesanan.getIdPesanan()).append("\n");
        sb.append("Pemasok: ").append(pesanan.getNamaPemasok()).append("\n");
        sb.append("Status: ").append(pesanan.getStatus().name()).append("\n\n");
        for (DetailPesanan d : pesanan.getDaftarDetail()) {
            sb.append(d.getBarang().getKodeBarang()).append(" - ")
              .append(d.getBarang().getNamaBarang())
              .append(" | pesan ").append(d.getJumlah())
              .append(" | terima ").append(d.getJumlahDiterima())
              .append(" | Rp ").append(Struk.formatRupiah(d.getHargaBeli()))
              .append("\n");
        }
        sb.append("\nTotal pesanan: Rp ").append(Struk.formatRupiah(pesanan.getTotal()));
        JTextArea area = new JTextArea(sb.toString(), 14, 50);
        area.setEditable(false);
        JOptionPane.showMessageDialog(this, new JScrollPane(area),
            "Detail Pesanan", JOptionPane.INFORMATION_MESSAGE);
    }
}