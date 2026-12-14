package com.sinarmart.pos.gui;

import com.sinarmart.pos.model.DetailPesanan;
import com.sinarmart.pos.model.PesananPembelian;
import com.sinarmart.pos.service.Struk;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Panel khusus akun pemasok. Hanya menampilkan pesanan pembelian (PO) milik
 * pemasok yang sedang login beserta status penerimaan barang, verifikasi
 * kerusakan, serta status pembayaran/utang dan jatuh temponya.
 */
public class PemasokPanel extends JPanel {
    private static final DateTimeFormatter TGL_WAKTU =
        DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter TGL = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final List<PesananPembelian> semuaPesanan;
    private final List<PesananPembelian> pesananMilik = new ArrayList<>();
    private final String idPemasok;
    private final String namaPemasok;

    private final DefaultTableModel modelPesanan;
    private final JTable tabelPesanan;
    private final JLabel lblRingkasan;

    public PemasokPanel(List<PesananPembelian> semuaPesanan, String idPemasok, String namaPemasok) {
        this.semuaPesanan = semuaPesanan;
        this.idPemasok = idPemasok;
        this.namaPemasok = namaPemasok;

        setLayout(new BorderLayout(0, 12));
        setBackground(Tema.BG);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        JPanel kepala = Tema.transparan(new BorderLayout());
        JPanel teks = Tema.transparan();
        teks.setLayout(new BoxLayout(teks, BoxLayout.Y_AXIS));
        teks.add(Tema.judul("Pengadaan PO Milik Saya", 16f));
        teks.add(Box.createVerticalStrut(4));
        teks.add(Tema.lembut("Pemasok: " + (namaPemasok != null ? namaPemasok : "-")
            + " (" + (idPemasok != null ? idPemasok : "-") + ")", 11f));
        kepala.add(teks, BorderLayout.WEST);

        JButton btnRefresh = Tema.tombolGaris("Refresh");
        btnRefresh.addActionListener(e -> perbaruiData());
        kepala.add(btnRefresh, BorderLayout.EAST);
        add(kepala, BorderLayout.NORTH);

        lblRingkasan = Tema.teks(" ", 11f);
        JPanel ringkasan = Tema.transparan(new BorderLayout());
        ringkasan.setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 0));
        ringkasan.add(lblRingkasan, BorderLayout.WEST);
        add(ringkasan, BorderLayout.SOUTH);

        modelPesanan = new DefaultTableModel(new String[]{
            "ID Pesanan", "Tanggal Pesan", "Total", "Status Pesanan",
            "Pembayaran", "Jatuh Tempo", "Status Bayar"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tabelPesanan = new JTable(modelPesanan);
        Tema.gayaTabel(tabelPesanan);
        tabelPesanan.getColumnModel().getColumn(3).setPreferredWidth(140);
        tabelPesanan.getColumnModel().getColumn(6).setPreferredWidth(110);

        JPanel tengah = Tema.kartu(new BorderLayout(0, 10));
        tengah.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        tengah.add(Tema.gulir(tabelPesanan), BorderLayout.CENTER);

        JPanel aksi = Tema.transparan(new FlowLayout(FlowLayout.RIGHT, 7, 0));
        JButton btnDetail = Tema.tombolUtama("Lihat Detail Pesanan");
        btnDetail.addActionListener(e -> lihatDetail());
        aksi.add(btnDetail);
        tengah.add(aksi, BorderLayout.SOUTH);
        add(tengah, BorderLayout.CENTER);

        tabelPesanan.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    lihatDetail();
                }
            }
        });

        perbaruiData();
    }

    /** Memuat ulang PO milik pemasok yang sedang login saja. */
    public void perbaruiData() {
        pesananMilik.clear();
        modelPesanan.setRowCount(0);

        if (idPemasok != null) {
            for (PesananPembelian p : semuaPesanan) {
                if (idPemasok.equalsIgnoreCase(p.getIdPemasok())) {
                    pesananMilik.add(p);
                }
            }
        }

        double totalUtang = 0;
        double totalTransaksi = 0;
        for (PesananPembelian p : pesananMilik) {
            if (p.getStatus() != PesananPembelian.Status.DIBATALKAN) {
                totalTransaksi += p.getTotalDiterima();
            }
            if ("UTANG".equalsIgnoreCase(p.getMetodePembayaran()) && !p.isDibayar()
                && p.getStatus() == PesananPembelian.Status.DITERIMA) {
                totalUtang += p.getTotalDiterima();
            }
            modelPesanan.addRow(new Object[]{
                p.getIdPesanan(),
                p.getWaktuPesanan().format(TGL_WAKTU),
                Struk.formatRupiah(p.getTotal()),
                labelStatus(p),
                labelPembayaran(p),
                p.getJatuhTempo() != null ? p.getJatuhTempo().format(TGL) : "-",
                labelStatusBayar(p)
            });
        }

        lblRingkasan.setText("Jumlah PO: " + pesananMilik.size()
            + "   |   Nilai diterima: " + Struk.formatRupiah(totalTransaksi)
            + "   |   Utang toko ke pemasok: " + Struk.formatRupiah(totalUtang));
    }

    private void lihatDetail() {
        int row = tabelPesanan.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Pilih salah satu pesanan terlebih dahulu.",
                "Belum Ada Pilihan", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int modelRow = tabelPesanan.convertRowIndexToModel(row);
        String id = (String) modelPesanan.getValueAt(modelRow, 0);
        PesananPembelian pesanan = null;
        for (PesananPembelian p : pesananMilik) {
            if (p.getIdPesanan().equals(id)) {
                pesanan = p;
                break;
            }
        }
        if (pesanan == null) {
            return;
        }
        tampilkanDetail(pesanan);
    }

    private void tampilkanDetail(PesananPembelian p) {
        JPanel isi = new JPanel();
        isi.setLayout(new BoxLayout(isi, BoxLayout.Y_AXIS));
        isi.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

        isi.add(Tema.judul("PO " + p.getIdPesanan(), 14f));
        isi.add(Box.createVerticalStrut(6));
        isi.add(Tema.teks("Pemasok: " + p.getNamaPemasok()
            + " (" + p.getIdPemasok() + ")", 11f));
        isi.add(Tema.teks("Tanggal pesan: " + p.getWaktuPesanan().format(TGL_WAKTU), 11f));
        isi.add(Tema.teks("Status pesanan: " + labelStatus(p), 11f));
        isi.add(Tema.teks("Waktu terima: "
            + (p.getWaktuTerima() != null ? p.getWaktuTerima().format(TGL_WAKTU) : "-"), 11f));
        isi.add(Box.createVerticalStrut(10));

        isi.add(Tema.judul("Rincian Barang", 12f));
        DefaultTableModel modelDetail = new DefaultTableModel(new String[]{
            "Barcode", "Nama Barang", "Dipesan", "Diterima", "Rusak", "Verifikasi"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        for (DetailPesanan d : p.getDaftarDetail()) {
            modelDetail.addRow(new Object[]{
                d.getBarang().getKodeBarang(),
                d.getBarang().getNamaBarang(),
                d.getJumlah(),
                d.getJumlahDiterima(),
                d.getJumlahRusak(),
                labelVerifikasi(d)
            });
        }
        JTable tabelDetail = new JTable(modelDetail);
        Tema.gayaTabel(tabelDetail);
        tabelDetail.getColumnModel().getColumn(1).setPreferredWidth(180);
        JScrollPane gulir = Tema.gulir(tabelDetail);
        gulir.setPreferredSize(new Dimension(620, 170));
        isi.add(gulir);
        isi.add(Box.createVerticalStrut(10));

        isi.add(Tema.judul("Pembayaran", 12f));
        isi.add(Tema.teks("Metode: " + labelPembayaran(p), 11f));
        isi.add(Tema.teks("Total pesanan: " + Struk.formatRupiah(p.getTotal()), 11f));
        isi.add(Tema.teks("Nilai barang diterima: "
            + Struk.formatRupiah(p.getTotalDiterima()), 11f));
        isi.add(Tema.teks("Jatuh tempo: "
            + (p.getJatuhTempo() != null ? p.getJatuhTempo().format(TGL) : "-"), 11f));
        isi.add(Tema.teks("Status bayar: " + labelStatusBayar(p), 11f));
        isi.add(Tema.teks("Waktu bayar: "
            + (p.getWaktuBayar() != null ? p.getWaktuBayar().format(TGL_WAKTU) : "-"), 11f));
        if (p.isTerlambat()) {
            isi.add(Tema.teks("PERHATIAN: pembayaran utang sudah melewati jatuh tempo.", 11f));
        }

        JScrollPane gulirIsi = new JScrollPane(isi);
        gulirIsi.setPreferredSize(new Dimension(680, 440));
        JOptionPane.showMessageDialog(this, gulirIsi,
            "Detail Pesanan " + p.getIdPesanan(), JOptionPane.PLAIN_MESSAGE);
    }

    private static String labelStatus(PesananPembelian p) {
        return switch (p.getStatus()) {
            case DIPESAN -> "Menunggu Penerimaan";
            case DITERIMA -> "Diterima";
            case DIBATALKAN -> "Dibatalkan";
            default -> "Draft";
        };
    }

    private static String labelPembayaran(PesananPembelian p) {
        String metode = p.getMetodePembayaran();
        if (metode == null || metode.trim().isEmpty()) {
            return "Belum ditentukan";
        }
        return metode.toUpperCase();
    }

    private static String labelStatusBayar(PesananPembelian p) {
        if (p.getStatus() != PesananPembelian.Status.DITERIMA) {
            return "-";
        }
        if (p.isDibayar()) {
            return "Lunas";
        }
        if ("UTANG".equalsIgnoreCase(p.getMetodePembayaran())) {
            return p.isTerlambat() ? "Toko Terlambat Membayar" : "Toko Belum Membayar";
        }
        return "Belum Lunas";
    }

    private static String labelVerifikasi(DetailPesanan d) {
        if (d.getJumlahRusak() <= 0) {
            return "-";
        }
        return d.isRusakDiverifikasi() ? "Terverifikasi" : "Menunggu Verifikasi";
    }
}
