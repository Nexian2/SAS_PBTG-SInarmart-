package com.sinarmart.pos.gui;

import com.sinarmart.pos.model.Barang;
import com.sinarmart.pos.model.DetailRetur;
import com.sinarmart.pos.model.DetailTransaksi;
import com.sinarmart.pos.model.Retur;
import com.sinarmart.pos.model.Transaksi;
import com.sinarmart.pos.service.Struk;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Panel laporan untuk pemilik: ringkasan penjualan, laba kotor,
 * barang terlaris, dan daftar stok menipis.
 */
public class LaporanPanel extends JPanel {
    private final List<Barang> daftarBarang;
    private final List<Transaksi> daftarTransaksi;
    private final List<Retur> daftarRetur;
    private final JComboBox<String> cmbPeriode;
    private final JLabel lblTotalTransaksi;
    private final JLabel lblTotalPenjualan;
    private final JLabel lblTotalDiskon;
    private final JLabel lblLabaKotor;
    private final JLabel lblTotalRetur;
    private final JLabel lblTotalKerugian;
    private final DefaultTableModel modelTerlaris;
    private final DefaultTableModel modelStokMenipis;

    public LaporanPanel(List<Barang> daftarBarang, List<Transaksi> daftarTransaksi) {
        this(daftarBarang, daftarTransaksi, List.of());
    }

    public LaporanPanel(List<Barang> daftarBarang, List<Transaksi> daftarTransaksi,
                        List<Retur> daftarRetur) {
        this.daftarBarang = daftarBarang;
        this.daftarTransaksi = daftarTransaksi;
        this.daftarRetur = daftarRetur != null ? daftarRetur : List.of();

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel pnlHeader = new JPanel(new BorderLayout(10, 0));
        JLabel lblJudul = new JLabel("Laporan Penjualan dan Stok");
        lblJudul.setFont(lblJudul.getFont().deriveFont(Font.BOLD, 16f));
        pnlHeader.add(lblJudul, BorderLayout.WEST);

        JPanel pnlKontrol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlKontrol.add(new JLabel("Periode:"));
        cmbPeriode = new JComboBox<>(new String[]{
            "Hari Ini", "7 Hari Terakhir", "30 Hari Terakhir", "Semua"
        });
        cmbPeriode.addActionListener(e -> perbarui());
        pnlKontrol.add(cmbPeriode);
        JButton btnRefresh = new JButton("Refresh");
        btnRefresh.addActionListener(e -> perbarui());
        pnlKontrol.add(btnRefresh);
        pnlHeader.add(pnlKontrol, BorderLayout.EAST);
        add(pnlHeader, BorderLayout.NORTH);

        lblTotalTransaksi = new JLabel("0");
        lblTotalPenjualan = new JLabel("Rp 0");
        lblTotalDiskon = new JLabel("Rp 0");
        lblLabaKotor = new JLabel("Rp 0");
        lblTotalRetur = new JLabel("Rp 0");
        lblTotalKerugian = new JLabel("Rp 0");

        JPanel pnlRingkasan = new JPanel(new GridLayout(2, 3, 10, 8));
        pnlRingkasan.add(kartu("Jumlah Transaksi", lblTotalTransaksi));
        pnlRingkasan.add(kartu("Total Penjualan", lblTotalPenjualan));
        pnlRingkasan.add(kartu("Total Diskon", lblTotalDiskon));
        pnlRingkasan.add(kartu("Laba Kotor", lblLabaKotor));
        pnlRingkasan.add(kartu("Retur Disetujui", lblTotalRetur));
        pnlRingkasan.add(kartu("Kerugian Retur", lblTotalKerugian));

        JPanel pnlTengah = new JPanel(new BorderLayout(10, 10));
        pnlTengah.add(pnlRingkasan, BorderLayout.NORTH);

        JPanel pnlTabel = new JPanel(new GridLayout(1, 2, 10, 0));

        modelTerlaris = new DefaultTableModel(new String[]{
            "Kode", "Nama Barang", "Terjual"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable tabelTerlaris = new JTable(modelTerlaris);
        tabelTerlaris.setRowHeight(24);
        JPanel pnlTerlaris = new JPanel(new BorderLayout(5, 5));
        pnlTerlaris.setBorder(BorderFactory.createTitledBorder("Barang Terlaris"));
        pnlTerlaris.add(new JScrollPane(tabelTerlaris), BorderLayout.CENTER);

        modelStokMenipis = new DefaultTableModel(new String[]{
            "Kode", "Nama Barang", "Stok", "Stok Min"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable tabelStok = new JTable(modelStokMenipis);
        tabelStok.setRowHeight(24);
        JPanel pnlStok = new JPanel(new BorderLayout(5, 5));
        pnlStok.setBorder(BorderFactory.createTitledBorder("Stok Menipis"));
        pnlStok.add(new JScrollPane(tabelStok), BorderLayout.CENTER);

        pnlTabel.add(pnlTerlaris);
        pnlTabel.add(pnlStok);
        pnlTengah.add(pnlTabel, BorderLayout.CENTER);

        add(pnlTengah, BorderLayout.CENTER);
        perbarui();
    }

    private JPanel kartu(String judul, JLabel nilai) {
        JPanel pnl = new JPanel(new BorderLayout(0, 4));
        pnl.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(208, 215, 222)),
            BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        JLabel lblJudul = new JLabel(judul);
        lblJudul.setForeground(Color.GRAY);
        nilai.setFont(nilai.getFont().deriveFont(Font.BOLD, 16f));
        pnl.add(lblJudul, BorderLayout.NORTH);
        pnl.add(nilai, BorderLayout.CENTER);
        return pnl;
    }

    public void perbarui() {
        LocalDate batas = batasPeriode();
        List<Transaksi> terpilih = new ArrayList<>();
        for (Transaksi t : daftarTransaksi) {
            if (batas == null || !t.getWaktuTransaksi().toLocalDate().isBefore(batas)) {
                terpilih.add(t);
            }
        }

        double totalPenjualan = 0;
        double totalDiskon = 0;
        double labaKotor = 0;
        double totalRetur = 0;
        double totalKerugian = 0;
        Map<String, Integer> jumlahTerjual = new LinkedHashMap<>();
        Map<String, String> namaBarang = new HashMap<>();

        for (Transaksi t : terpilih) {
            totalPenjualan += t.getTotalAkhir();
            totalDiskon += t.getDiskon();
            for (DetailTransaksi d : t.getDaftarDetail()) {
                String kode = d.getBarang().getKodeBarang();
                namaBarang.put(kode, d.getBarang().getNamaBarang());
                jumlahTerjual.merge(kode, d.getJumlah(), Integer::sum);
                labaKotor += (d.getHargaSatuan() - d.getBarang().getHargaBeli()) * d.getJumlah();
            }
        }

        for (Retur r : daftarRetur) {
            if (r.getStatus() != Retur.Status.DISETUJUI) {
                continue;
            }
            if (batas != null && r.getWaktu().toLocalDate().isBefore(batas)) {
                continue;
            }
            totalRetur += r.getTotalKembali();
            totalKerugian += r.getKerugian();
            for (DetailRetur d : r.getDaftarDetail()) {
                // Uang kembali mengurangi laba; barang baik kembali ke stok
                // sehingga harga belinya tidak lagi menjadi beban.
                labaKotor -= d.getSubtotal();
                if (d.getKondisi() == DetailRetur.Kondisi.BAIK) {
                    labaKotor += d.getBarang().getHargaBeli() * d.getJumlah();
                }
            }
        }

        lblTotalTransaksi.setText(String.valueOf(terpilih.size()));
        lblTotalPenjualan.setText("Rp " + Struk.formatRupiah(totalPenjualan));
        lblTotalDiskon.setText("Rp " + Struk.formatRupiah(totalDiskon));
        lblLabaKotor.setText("Rp " + Struk.formatRupiah(labaKotor));
        lblTotalRetur.setText("Rp " + Struk.formatRupiah(totalRetur));
        lblTotalKerugian.setText("Rp " + Struk.formatRupiah(totalKerugian));

        List<Map.Entry<String, Integer>> urutan = new ArrayList<>(jumlahTerjual.entrySet());
        urutan.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));
        modelTerlaris.setRowCount(0);
        for (Map.Entry<String, Integer> e : urutan) {
            modelTerlaris.addRow(new Object[]{
                e.getKey(), namaBarang.get(e.getKey()), e.getValue()
            });
            if (modelTerlaris.getRowCount() >= 10) {
                break;
            }
        }

        modelStokMenipis.setRowCount(0);
        for (Barang b : daftarBarang) {
            if (b.isAktif() && b.isStokMenipis()) {
                modelStokMenipis.addRow(new Object[]{
                    b.getKodeBarang(), b.getNamaBarang(), b.getStok(), b.getStokMinimum()
                });
            }
        }
    }

    private LocalDate batasPeriode() {
        String pilihan = (String) cmbPeriode.getSelectedItem();
        if ("Hari Ini".equals(pilihan)) {
            return LocalDate.now();
        }
        if ("7 Hari Terakhir".equals(pilihan)) {
            return LocalDate.now().minusDays(6);
        }
        if ("30 Hari Terakhir".equals(pilihan)) {
            return LocalDate.now().minusDays(29);
        }
        return null;
    }
}