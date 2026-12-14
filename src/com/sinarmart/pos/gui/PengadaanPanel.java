package com.sinarmart.pos.gui;

import com.sinarmart.pos.model.Barang;
import com.sinarmart.pos.model.DetailPesanan;
import com.sinarmart.pos.model.Pemasok;
import com.sinarmart.pos.model.PesananPembelian;
import com.sinarmart.pos.model.Peran;
import com.sinarmart.pos.service.PengadaanService;
import com.sinarmart.pos.service.Struk;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Panel pengadaan (P2): peringatan stok menipis, pengadaan PO dengan
 * nomor otomatis, penerimaan barang baik/rusak, verifikasi pemilik, dan
 * utang dagang pemasok.
 */
public class PengadaanPanel extends JPanel {
    private static final DateTimeFormatter TGL_WAKTU =
        DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter TGL = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final List<Barang> daftarBarang;
    private final List<Pemasok> daftarPemasok;
    private final List<PesananPembelian> daftarPesanan;
    private final Peran peran;
    private final Runnable onBerubah;

    private final JComboBox<Pemasok> cmbPemasok;
    private final DefaultTableModel modelStok;
    private final DefaultTableModel modelPesanan;
    private final DefaultTableModel modelRusak;
    private final JTable tabelStok;
    private final JTable tabelPesanan;
    private final JTable tabelRusak;
    private final JTabbedPane tabIntern;

    public PengadaanPanel(List<Barang> daftarBarang, List<Pemasok> daftarPemasok,
                          List<PesananPembelian> daftarPesanan, Runnable onBerubah) {
        this(daftarBarang, daftarPemasok, daftarPesanan, Peran.ADMIN_GUDANG, onBerubah);
    }

    public PengadaanPanel(List<Barang> daftarBarang, List<Pemasok> daftarPemasok,
                          List<PesananPembelian> daftarPesanan, Peran peran,
                          Runnable onBerubah) {
        this.daftarBarang = daftarBarang;
        this.daftarPemasok = daftarPemasok;
        this.daftarPesanan = daftarPesanan;
        this.peran = peran != null ? peran : Peran.ADMIN_GUDANG;
        this.onBerubah = onBerubah;

        setLayout(new BorderLayout());
        setBackground(Tema.BG);

        cmbPemasok = new JComboBox<>();
        Tema.gayaCombo(cmbPemasok);
        cmbPemasok.setPreferredSize(new Dimension(240, 36));

        modelStok = new DefaultTableModel(new String[]{
            "Barcode", "Nama Barang", "Stok", "Stok Min", "Jumlah Pesan", "Harga Beli",
            "Status Pesanan"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return c == 4; }
            @Override public Class<?> getColumnClass(int c) {
                return c == 4 ? Integer.class : Object.class;
            }
            @Override public void setValueAt(Object value, int row, int col) {
                if (col != 4) {
                    super.setValueAt(value, row, col);
                    return;
                }
                int qty;
                try {
                    qty = Integer.parseInt(String.valueOf(value).trim());
                } catch (NumberFormatException e) {
                    qty = 1;
                }
                super.setValueAt(Math.max(1, qty), row, col);
            }
        };
        tabelStok = new JTable(modelStok);
        Tema.gayaTabel(tabelStok);
        tabelStok.getColumnModel().getColumn(1).setPreferredWidth(180);

        modelPesanan = new DefaultTableModel(new String[]{
            "ID Pesanan", "Pemasok", "Tanggal", "Total", "Status", "Pembayaran",
            "Jatuh Tempo", "Status Bayar", "Barang Rusak"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tabelPesanan = new JTable(modelPesanan);
        Tema.gayaTabel(tabelPesanan);
        tabelPesanan.getColumnModel().getColumn(1).setPreferredWidth(150);

        modelRusak = new DefaultTableModel(new String[]{
            "ID Pesanan", "Pemasok", "Barcode", "Nama Barang", "Diterima", "Rusak",
            "Status", "Tanggal Terima"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tabelRusak = new JTable(modelRusak);
        Tema.gayaTabel(tabelRusak);
        tabelRusak.getColumnModel().getColumn(3).setPreferredWidth(180);

        tabIntern = new JTabbedPane();
        tabIntern.setFont(Tema.font(Font.BOLD, 12.5f));
        tabIntern.addTab("Stok Menipis", buatPanelStok());
        tabIntern.addTab("Pengadaan PO", buatPanelPesanan());
        tabIntern.addTab("Barang Rusak", buatPanelRusak());
        add(tabIntern, BorderLayout.CENTER);

        perbaruiSemua();
    }

    private JPanel buatPanelStok() {
        Tema.PanelKartu pnl = Tema.kartu(new BorderLayout(0, 12));
        pnl.setBorder(new javax.swing.border.EmptyBorder(18, 20, 16, 20));

        JPanel kepala = Tema.transparan(new BorderLayout(10, 0));
        JPanel teks = Tema.transparan();
        teks.setLayout(new BoxLayout(teks, BoxLayout.Y_AXIS));
        teks.add(Tema.judul("Peringatan Stok Menipis", 15f));
        teks.add(Box.createVerticalStrut(3));
        teks.add(Tema.lembut("Barang dengan stok di bawah atau sama dengan batas minimum "
            + "otomatis masuk daftar kebutuhan pengadaan.", 10.5f));
        kepala.add(teks, BorderLayout.WEST);

        JPanel kontrol = Tema.transparan(new FlowLayout(FlowLayout.RIGHT, 7, 0));
        kontrol.add(Tema.lembut("Pemasok:", 11.5f));
        kontrol.add(cmbPemasok);
        JButton btnPemasok = Tema.tombolGaris("Kelola Pemasok");
        btnPemasok.addActionListener(e -> {
            Frame parent = (Frame) SwingUtilities.getWindowAncestor(this);
            PemasokDialog dialog = new PemasokDialog(parent, daftarPemasok, this::perbaruiSemua);
            dialog.setVisible(true);
        });
        kontrol.add(btnPemasok);
        kepala.add(kontrol, BorderLayout.EAST);
        pnl.add(kepala, BorderLayout.NORTH);

        pnl.add(Tema.gulir(tabelStok), BorderLayout.CENTER);

        JPanel bawah = Tema.transparan(new BorderLayout(10, 0));
        JLabel info = Tema.lembut("Kuantitas pada kolom Jumlah Pesan dapat disesuaikan. "
            + "Nomor PO dibuat otomatis dan berstatus \"Menunggu Penerimaan\".",
            10.5f);
        bawah.add(info, BorderLayout.CENTER);
        JButton btnBuat = Tema.tombolUtama("Buat Pengadaan PO dari Stok Menipis");
        btnBuat.addActionListener(e -> buatPesanan());
        bawah.add(btnBuat, BorderLayout.EAST);
        pnl.add(bawah, BorderLayout.SOUTH);
        return pnl;
    }

    private JPanel buatPanelPesanan() {
        Tema.PanelKartu pnl = Tema.kartu(new BorderLayout(0, 12));
        pnl.setBorder(new javax.swing.border.EmptyBorder(18, 20, 16, 20));

        JPanel kepala = Tema.transparan(new BorderLayout());
        JPanel teks = Tema.transparan();
        teks.setLayout(new BoxLayout(teks, BoxLayout.Y_AXIS));
        teks.add(Tema.judul("Pengadaan PO", 15f));
        teks.add(Box.createVerticalStrut(3));
        teks.add(Tema.lembut(peran == Peran.PEMILIK
            ? "Pemilik dapat menerima barang, memverifikasi kerusakan, dan membayar "
                + "utang dagang toko kepada pemasok."
            : "Catat penerimaan fisik dan pembayaran tunai/utang dagang toko kepada pemasok.",
            10.5f));
        kepala.add(teks, BorderLayout.WEST);
        JButton btnRefresh = Tema.tombolGaris("Refresh");
        btnRefresh.addActionListener(e -> perbaruiSemua());
        kepala.add(btnRefresh, BorderLayout.EAST);
        pnl.add(kepala, BorderLayout.NORTH);

        pnl.add(Tema.gulir(tabelPesanan), BorderLayout.CENTER);

        JPanel aksi = Tema.transparan(new FlowLayout(FlowLayout.RIGHT, 7, 0));
        JButton btnDetail = Tema.tombolGaris("Lihat Detail");
        btnDetail.addActionListener(e -> lihatDetail());
        JButton btnPesan = Tema.tombolGaris("Pesan");
        btnPesan.addActionListener(e -> pesan());
        JButton btnTerima = Tema.tombolLembut("Terima Barang");
        btnTerima.addActionListener(e -> terimaBarang());
        JButton btnBayar = Tema.tombolLembut("Bayar Utang");
        btnBayar.addActionListener(e -> bayarUtang());
        JButton btnBatal = Tema.tombolGaris("Batalkan");
        btnBatal.addActionListener(e -> batalkan());
        aksi.add(btnDetail);
        aksi.add(btnPesan);
        aksi.add(btnTerima);
        aksi.add(btnBayar);
        aksi.add(btnBatal);
        pnl.add(aksi, BorderLayout.SOUTH);
        return pnl;
    }

    private JPanel buatPanelRusak() {
        Tema.PanelKartu pnl = Tema.kartu(new BorderLayout(0, 12));
        pnl.setBorder(new javax.swing.border.EmptyBorder(18, 20, 16, 20));

        JPanel kepala = Tema.transparan(new BorderLayout());
        JPanel teks = Tema.transparan();
        teks.setLayout(new BoxLayout(teks, BoxLayout.Y_AXIS));
        teks.add(Tema.judul("Barang Masuk Bermasalah", 15f));
        teks.add(Box.createVerticalStrut(3));
        teks.add(Tema.lembut("Barang rusak tidak menambah stok jual. "
            + "Pemilik memverifikasi untuk mengirimkannya ke retur pemasok.", 10.5f));
        kepala.add(teks, BorderLayout.WEST);
        JLabel lencana = Tema.lencana("MENUNGGU VERIFIKASI PEMILIK",
            Tema.KUNING_MUDA, Tema.TEKS);
        kepala.add(lencana, BorderLayout.EAST);
        pnl.add(kepala, BorderLayout.NORTH);

        pnl.add(Tema.gulir(tabelRusak), BorderLayout.CENTER);

        JPanel bawah = Tema.transparan(new BorderLayout(10, 0));
        JLabel info = Tema.lembut(peran == Peran.PEMILIK
            ? "Pilih baris rusak lalu verifikasi. Barang akan tercatat pada daftar retur pemasok."
            : "Verifikasi kerusakan hanya dapat dilakukan oleh Pemilik.", 10.5f);
        bawah.add(info, BorderLayout.CENTER);

        JButton btnVerifikasi = Tema.tombolUtama("Verifikasi Pemilik");
        btnVerifikasi.setEnabled(peran == Peran.PEMILIK);
        btnVerifikasi.setToolTipText(peran == Peran.PEMILIK
            ? "Setujui barang rusak untuk retur ke pemasok"
            : "Hanya pemilik yang dapat memverifikasi");
        btnVerifikasi.addActionListener(e -> verifikasiRusak());
        bawah.add(btnVerifikasi, BorderLayout.EAST);
        pnl.add(bawah, BorderLayout.SOUTH);
        return pnl;
    }

    public void perbaruiSemua() {
        perbaruiPemasok();
        perbaruiTabelStok();
        perbaruiTabelPesanan();
        perbaruiTabelRusak();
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
            int rusak = p.getTotalRusak();
            String infoRusak = rusak == 0 ? "-"
                : rusak + (p.adaRusakMenungguVerifikasi() ? " (menunggu)" : " (retur)");
            modelPesanan.addRow(new Object[]{
                p.getIdPesanan(),
                p.getNamaPemasok(),
                p.getWaktuPesanan().format(TGL_WAKTU),
                "Rp " + Struk.formatRupiah(p.getTotal()),
                labelStatus(p.getStatus()),
                pembayaran,
                jatuhTempo,
                statusBayar,
                infoRusak
            });
        }
    }

    private void perbaruiTabelRusak() {
        modelRusak.setRowCount(0);
        for (PesananPembelian p : daftarPesanan) {
            for (DetailPesanan d : p.getDaftarDetail()) {
                if (d.getJumlahRusak() <= 0) {
                    continue;
                }
                String status = d.isRusakDiverifikasi()
                    ? "Dikirim ke Retur Pemasok"
                    : "Menunggu Verifikasi Pemilik";
                String tanggal = p.getWaktuTerima() == null
                    ? "-" : p.getWaktuTerima().format(TGL_WAKTU);
                modelRusak.addRow(new Object[]{
                    p.getIdPesanan(),
                    p.getNamaPemasok(),
                    d.getBarang().getKodeBarang(),
                    d.getBarang().getNamaBarang(),
                    d.getJumlahDiterima(),
                    d.getJumlahRusak(),
                    status,
                    tanggal
                });
            }
        }
    }

    private static String labelStatus(PesananPembelian.Status status) {
        return switch (status) {
            case DIPESAN -> "Menunggu Penerimaan";
            case DITERIMA -> "Diterima";
            case DIBATALKAN -> "Dibatalkan";
            default -> "Draft";
        };
    }

    private PesananPembelian pesananTerpilih() {
        int row = tabelPesanan.getSelectedRow();
        if (row == -1) {
            return null;
        }
        int modelRow = tabelPesanan.convertRowIndexToModel(row);
        String id = (String) modelPesanan.getValueAt(modelRow, 0);
        for (PesananPembelian p : daftarPesanan) {
            if (p.getIdPesanan().equals(id)) {
                return p;
            }
        }
        return null;
    }

    private PesananPembelian pesananRusakTerpilih() {
        int row = tabelRusak.getSelectedRow();
        if (row == -1) {
            return null;
        }
        int modelRow = tabelRusak.convertRowIndexToModel(row);
        String id = (String) modelRusak.getValueAt(modelRow, 0);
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
            Map<String, Integer> jumlahPesan = new LinkedHashMap<>();
            for (int r = 0; r < modelStok.getRowCount(); r++) {
                String kode = String.valueOf(modelStok.getValueAt(r, 0));
                int qty;
                try {
                    qty = Integer.parseInt(String.valueOf(
                        modelStok.getValueAt(r, 4)).trim());
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException(
                        "Kuantitas pesan harus berupa angka bulat");
                }
                if (qty <= 0) {
                    throw new IllegalArgumentException(
                        "Kuantitas pesan harus lebih dari 0");
                }
                jumlahPesan.put(kode, qty);
            }
            PesananPembelian pesanan = PengadaanService.buatPesananStokMenipis(
                daftarBarang, daftarPesanan, pemasok, jumlahPesan);
            perbaruiSemua();
            tabIntern.setSelectedIndex(1);
            JOptionPane.showMessageDialog(this,
                "PO " + pesanan.getIdPesanan() + " diterbitkan untuk "
                + pemasok.getNama() + ".\nStatus: Menunggu Penerimaan.",
                "Pesanan Dibuat", JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                "Pesanan Ditolak", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void pesan() {
        PesananPembelian pesanan = pesananTerpilih();
        if (pesanan == null) {
            JOptionPane.showMessageDialog(this, "Pilih pesanan terlebih dahulu",
                "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            PengadaanService.pesan(pesanan, daftarPesanan);
            perbaruiSemua();
            JOptionPane.showMessageDialog(this,
                "Pesanan " + pesanan.getIdPesanan() + " dikirim ke pemasok.\n"
                + "Status: Menunggu Penerimaan.",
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
                "Barang hanya dapat diterima pada pesanan berstatus Menunggu Penerimaan",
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
            Map<String, Integer> rusak = dialog.getJumlahRusak();
            PengadaanService.terima(pesanan, daftarBarang, daftarPesanan, jumlah, rusak,
                dialog.getMetodePembayaran(), dialog.getJatuhTempo());
            perbaruiSemua();
            if (onBerubah != null) onBerubah.run();

            int totalBaik = 0;
            int totalRusak = 0;
            for (DetailPesanan d : pesanan.getDaftarDetail()) {
                totalBaik += d.getJumlahDiterima() - d.getJumlahRusak();
                totalRusak += d.getJumlahRusak();
            }
            String pesan = totalBaik + " barang baik ditambahkan ke stok jual.";
            if (totalRusak > 0) {
                pesan += "\n" + totalRusak + " barang rusak ditahan dengan status "
                    + "\"Menunggu Verifikasi Pemilik\" dan belum menambah stok jual.";
                tabIntern.setSelectedIndex(2);
            }
            JOptionPane.showMessageDialog(this, pesan,
                "Penerimaan Berhasil", JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                "Penerimaan Ditolak", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void verifikasiRusak() {
        if (peran != Peran.PEMILIK) {
            JOptionPane.showMessageDialog(this,
                "Akses Ditolak: verifikasi barang rusak hanya untuk Pemilik.",
                "Akses Ditolak", JOptionPane.ERROR_MESSAGE);
            return;
        }
        PesananPembelian pesanan = pesananRusakTerpilih();
        if (pesanan == null) {
            JOptionPane.showMessageDialog(this, "Pilih baris barang rusak terlebih dahulu",
                "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int jumlah = 0;
        for (DetailPesanan d : pesanan.getDaftarDetail()) {
            if (d.getJumlahRusak() > 0 && !d.isRusakDiverifikasi()) {
                jumlah += d.getJumlahRusak();
            }
        }
        if (jumlah == 0) {
            JOptionPane.showMessageDialog(this,
                "Barang rusak pada pesanan ini sudah diverifikasi",
                "Informasi", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int jawab = JOptionPane.showConfirmDialog(this,
            "Verifikasi " + jumlah + " barang rusak pada pesanan "
            + pesanan.getIdPesanan() + "?\n"
            + "Barang akan masuk daftar retur pemasok dan tidak menambah stok jual.",
            "Verifikasi Barang Rusak", JOptionPane.YES_NO_OPTION);
        if (jawab != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            PengadaanService.verifikasiBarangRusak(pesanan, daftarPesanan, daftarBarang);
            perbaruiSemua();
            if (onBerubah != null) onBerubah.run();
            JOptionPane.showMessageDialog(this,
                jumlah + " barang rusak diverifikasi dan masuk daftar retur pemasok.\n"
                + "Stok jual tidak berubah.",
                "Verifikasi Berhasil", JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                "Verifikasi Ditolak", JOptionPane.ERROR_MESSAGE);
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
        sb.append("Status: ").append(labelStatus(pesanan.getStatus())).append("\n");
        if (pesanan.getJatuhTempo() != null) {
            sb.append("Jatuh Tempo: ").append(pesanan.getJatuhTempo().format(TGL)).append("\n");
        }
        sb.append("\n");
        for (DetailPesanan d : pesanan.getDaftarDetail()) {
            sb.append(d.getBarang().getKodeBarang()).append(" - ")
              .append(d.getBarang().getNamaBarang())
              .append(" | pesan ").append(d.getJumlah())
              .append(" | terima ").append(d.getJumlahDiterima())
              .append(" | rusak ").append(d.getJumlahRusak())
              .append(" | Rp ").append(Struk.formatRupiah(d.getHargaBeli()))
              .append("\n");
        }
        sb.append("\nTotal pesanan: Rp ").append(Struk.formatRupiah(pesanan.getTotal()));
        sb.append("\nTotal diterima: Rp ")
          .append(Struk.formatRupiah(pesanan.getTotalDiterima()));
        JTextArea area = new JTextArea(sb.toString(), 14, 54);
        area.setEditable(false);
        area.setFont(Tema.font(Font.PLAIN, 12f));
        JOptionPane.showMessageDialog(this, new JScrollPane(area),
            "Detail Pesanan", JOptionPane.INFORMATION_MESSAGE);
    }
}