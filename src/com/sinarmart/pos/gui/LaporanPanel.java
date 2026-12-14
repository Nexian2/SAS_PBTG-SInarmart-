package com.sinarmart.pos.gui;

import com.sinarmart.pos.model.Barang;
import com.sinarmart.pos.model.DetailRetur;
import com.sinarmart.pos.model.DetailTransaksi;
import com.sinarmart.pos.model.PesananPembelian;
import com.sinarmart.pos.model.Retur;
import com.sinarmart.pos.model.Transaksi;
import com.sinarmart.pos.service.Struk;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.print.PrinterException;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Laporan pemilik (P6): omzet harian/mingguan/bulanan, komposisi metode
 * pembayaran, produk terlaris, laba kotor per barang, dan analisis stok
 * menipis. Tersedia ekspor CSV dan cetak.
 */
public class LaporanPanel extends JPanel {
    private static final DateTimeFormatter TGL = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TGL_WAKTU =
        DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Locale ID = Locale.of("id", "ID");

    private final List<Barang> daftarBarang;
    private final List<Transaksi> daftarTransaksi;
    private final List<Retur> daftarRetur;
    private final List<PesananPembelian> daftarPesanan;

    private final JComboBox<String> cmbPeriode;
    private final JLabel lblPeriodeAktif;
    private final JLabel lblTotalTransaksi;
    private final JLabel lblTotalPenjualan;
    private final JLabel lblTotalDiskon;
    private final JLabel lblLabaKotor;
    private final JLabel lblTotalRetur;
    private final JLabel lblTotalKerugian;
    private final JLabel lblUtang;
    private final JLabel lblPoAktif;
    private final JPanel panelGrafik;

    private final DefaultTableModel modelMetode;
    private final DefaultTableModel modelTerlaris;
    private final DefaultTableModel modelLaba;
    private final DefaultTableModel modelStokMenipis;

    public LaporanPanel(List<Barang> daftarBarang, List<Transaksi> daftarTransaksi) {
        this(daftarBarang, daftarTransaksi, List.of(), List.of());
    }

    public LaporanPanel(List<Barang> daftarBarang, List<Transaksi> daftarTransaksi,
                        List<Retur> daftarRetur) {
        this(daftarBarang, daftarTransaksi, daftarRetur, List.of());
    }

    public LaporanPanel(List<Barang> daftarBarang, List<Transaksi> daftarTransaksi,
                        List<Retur> daftarRetur, List<PesananPembelian> daftarPesanan) {
        this.daftarBarang = daftarBarang;
        this.daftarTransaksi = daftarTransaksi;
        this.daftarRetur = daftarRetur != null ? daftarRetur : List.of();
        this.daftarPesanan = daftarPesanan != null ? daftarPesanan : List.of();

        setLayout(new BorderLayout(0, 14));
        setBackground(Tema.BG);

        lblTotalTransaksi = new JLabel("0");
        lblTotalPenjualan = new JLabel("Rp 0");
        lblTotalDiskon = new JLabel("Rp 0");
        lblLabaKotor = new JLabel("Rp 0");
        lblTotalRetur = new JLabel("Rp 0");
        lblTotalKerugian = new JLabel("Rp 0");
        lblUtang = new JLabel("Rp 0");
        lblPoAktif = new JLabel("0");
        panelGrafik = Tema.transparan();
        panelGrafik.setLayout(new BoxLayout(panelGrafik, BoxLayout.Y_AXIS));
        panelGrafik.setBorder(new javax.swing.border.EmptyBorder(2, 0, 6, 0));

        JPanel atas = Tema.transparan(new BorderLayout(10, 0));
        JPanel teks = Tema.transparan();
        teks.setLayout(new BoxLayout(teks, BoxLayout.Y_AXIS));
        teks.add(Tema.judul("Laporan Penjualan & Laba", 15f));
        lblPeriodeAktif = Tema.lembut("Periode: Hari Ini", 10.5f);
        teks.add(Box.createVerticalStrut(3));
        teks.add(lblPeriodeAktif);
        atas.add(teks, BorderLayout.WEST);

        JPanel kontrol = Tema.transparan(new FlowLayout(FlowLayout.RIGHT, 7, 0));
        cmbPeriode = new JComboBox<>(new String[]{
            "Harian (Hari Ini)", "Mingguan (7 Hari)", "Bulanan (30 Hari)", "Semua"
        });
        Tema.gayaCombo(cmbPeriode);
        cmbPeriode.setPreferredSize(new Dimension(185, 36));
        cmbPeriode.addActionListener(e -> perbarui());
        JButton btnExport = Tema.tombolGaris("Ekspor CSV");
        btnExport.addActionListener(e -> eksporCsv());
        JButton btnCetak = Tema.tombolLembut("Cetak");
        btnCetak.addActionListener(e -> cetak());
        kontrol.add(Tema.lembut("Periode:", 11.5f));
        kontrol.add(cmbPeriode);
        kontrol.add(btnExport);
        kontrol.add(btnCetak);
        atas.add(kontrol, BorderLayout.EAST);
        JPanel utara = Tema.transparan(new BorderLayout(0, 10));
        utara.add(atas, BorderLayout.NORTH);

        JPanel kartu = new JPanel(new GridLayout(2, 4, 12, 12));
        kartu.setOpaque(false);
        kartu.add(kartuStat("Omzet", lblTotalPenjualan, Tema.HIJAU, "uang"));
        kartu.add(kartuStat("Transaksi", lblTotalTransaksi, Tema.BIRU, "riwayat"));
        kartu.add(kartuStat("Laba Kotor", lblLabaKotor, Tema.UNGU, "chart"));
        kartu.add(kartuStat("Diskon 5%", lblTotalDiskon, Tema.KUNING, "peringatan"));
        kartu.add(kartuStat("Retur Disetujui", lblTotalRetur, Tema.KUNING, "retur"));
        kartu.add(kartuStat("Kerugian Retur", lblTotalKerugian, Tema.MERAH, "peringatan"));
        kartu.add(kartuStat("Utang Toko ke Pemasok", lblUtang, Tema.MERAH, "uang"));
        kartu.add(kartuStat("PO Aktif", lblPoAktif, Tema.BIRU, "pengadaan"));
        utara.add(kartu, BorderLayout.CENTER);
        add(utara, BorderLayout.NORTH);

        modelMetode = new DefaultTableModel(new String[]{
            "Metode Pembayaran", "Jumlah Transaksi", "Omzet"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable tabelMetode = new JTable(modelMetode);
        Tema.gayaTabel(tabelMetode);

        modelTerlaris = new DefaultTableModel(new String[]{
            "Barcode", "Nama Barang", "Terjual", "Omzet", "Laba Kotor"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable tabelTerlaris = new JTable(modelTerlaris);
        Tema.gayaTabel(tabelTerlaris);
        tabelTerlaris.getColumnModel().getColumn(1).setPreferredWidth(180);

        modelLaba = new DefaultTableModel(new String[]{
            "Barcode", "Nama Barang", "Terjual", "Harga Beli", "Harga Jual",
            "Omzet", "HPP", "Laba Kotor", "Margin"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable tabelLaba = new JTable(modelLaba);
        Tema.gayaTabel(tabelLaba);
        tabelLaba.getColumnModel().getColumn(1).setPreferredWidth(180);
        tabelLaba.getColumnModel().getColumn(7).setPreferredWidth(110);

        modelStokMenipis = new DefaultTableModel(new String[]{
            "Barcode", "Nama Barang", "Stok", "Stok Min", "Saran Pesan", "Harga Beli"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable tabelStok = new JTable(modelStokMenipis);
        Tema.gayaTabel(tabelStok);
        tabelStok.getColumnModel().getColumn(1).setPreferredWidth(190);

        JTabbedPane tab = new JTabbedPane();
        tab.setFont(Tema.font(Font.BOLD, 12.5f));
        tab.addTab("Omzet & Produk Terlaris", buatTabRingkasan(tabelMetode, tabelTerlaris));
        tab.addTab("Laba Kotor per Barang", buatTabTabel(tabelLaba,
            "Laba kotor = harga jual - harga beli per item pada saat transaksi. "
            + "Harga beli disalin agar riwayat tidak berubah saat harga diperbarui."));
        tab.addTab("Analisis Stok Menipis", buatTabTabel(tabelStok,
            "Barang aktif dengan stok di bawah atau sama dengan batas minimum. "
            + "Gunakan menu Pengadaan untuk membuat PO."));
        add(tab, BorderLayout.CENTER);

        perbarui();
    }

    private JPanel buatTabRingkasan(JTable tabelMetode, JTable tabelTerlaris) {
        JPanel isi = new JPanel(new GridLayout(1, 2, 14, 0));
        isi.setOpaque(false);

        Tema.PanelKartu kiri = Tema.kartu(new BorderLayout(0, 8));
        kiri.setBorder(new javax.swing.border.EmptyBorder(14, 16, 14, 16));
        JPanel kepalaKiri = Tema.transparan();
        kepalaKiri.setLayout(new BoxLayout(kepalaKiri, BoxLayout.Y_AXIS));
        kepalaKiri.add(Tema.judul("Komposisi Metode Bayar", 13.5f));
        kepalaKiri.add(Box.createVerticalStrut(2));
        kepalaKiri.add(Tema.lembut("Tunai, QRIS, dan transfer bank.", 10f));
        kiri.add(kepalaKiri, BorderLayout.NORTH);
        kiri.add(Tema.gulir(tabelMetode), BorderLayout.CENTER);

        Tema.PanelKartu kanan = Tema.kartu(new BorderLayout(0, 8));
        kanan.setBorder(new javax.swing.border.EmptyBorder(14, 16, 14, 16));
        JPanel kepalaKanan = Tema.transparan();
        kepalaKanan.setLayout(new BoxLayout(kepalaKanan, BoxLayout.Y_AXIS));
        kepalaKanan.add(Tema.judul("Produk Terlaris", 13.5f));
        kepalaKanan.add(Box.createVerticalStrut(2));
        kepalaKanan.add(Tema.lembut("Diurutkan berdasarkan jumlah item terjual.", 10f));
        kanan.add(kepalaKanan, BorderLayout.NORTH);
        JPanel isiKanan = Tema.transparan(new BorderLayout(0, 6));
        isiKanan.add(panelGrafik, BorderLayout.NORTH);
        isiKanan.add(Tema.gulir(tabelTerlaris), BorderLayout.CENTER);
        kanan.add(isiKanan, BorderLayout.CENTER);

        isi.add(kiri);
        isi.add(kanan);
        return isi;
    }

    private JPanel buatTabTabel(JTable tabel, String catatan) {
        Tema.PanelKartu kartu = Tema.kartu(new BorderLayout(0, 8));
        kartu.setBorder(new javax.swing.border.EmptyBorder(14, 16, 12, 16));
        kartu.add(Tema.gulir(tabel), BorderLayout.CENTER);
        JLabel info = Tema.lembut(catatan, 10f);
        info.setBorder(new javax.swing.border.EmptyBorder(6, 0, 0, 0));
        kartu.add(info, BorderLayout.SOUTH);
        return kartu;
    }

    private Tema.PanelKartu kartuStat(String judul, JLabel nilai, Color warna, String ikon) {
        Tema.PanelKartu pnl = Tema.kartu(new BorderLayout(10, 0));
        pnl.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Color.GRAY),
            new javax.swing.border.EmptyBorder(8, 10, 8, 10)));

        JPanel teks = Tema.transparan();
        teks.setLayout(new BoxLayout(teks, BoxLayout.Y_AXIS));
        teks.add(Tema.lembut(judul, 10.5f));
        teks.add(Box.createVerticalStrut(2));
        teks.add(nilai);
        pnl.add(teks, BorderLayout.CENTER);
        return pnl;
    }

    private void perbaruiGrafik(List<Map.Entry<String, Integer>> urutan,
                                Map<String, String> namaBarang) {
        panelGrafik.removeAll();
        List<Map.Entry<String, Integer>> tampil = new ArrayList<>();
        int maks = 0;
        for (Map.Entry<String, Integer> e : urutan) {
            if (e.getValue() <= 0) continue;
            tampil.add(e);
            maks = Math.max(maks, e.getValue());
            if (tampil.size() >= 5) break;
        }
        if (tampil.isEmpty()) {
            panelGrafik.add(Tema.lembut("Belum ada penjualan untuk digrafikkan.", 10.5f));
        } else {
            for (Map.Entry<String, Integer> e : tampil) {
                String nama = namaBarang.getOrDefault(e.getKey(), e.getKey());
                if (nama.length() > 20) nama = nama.substring(0, 20);
                JPanel baris = Tema.transparan(new BorderLayout(8, 0));
                JLabel label = Tema.teks(nama, 10.5f);
                label.setPreferredSize(new Dimension(150, 18));
                JProgressBar bar = new JProgressBar(0, Math.max(1, maks));
                bar.setValue(e.getValue());
                bar.setStringPainted(true);
                bar.setString(e.getValue() + " item");
                baris.add(label, BorderLayout.WEST);
                baris.add(bar, BorderLayout.CENTER);
                baris.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
                panelGrafik.add(baris);
                panelGrafik.add(Box.createVerticalStrut(2));
            }
        }
        panelGrafik.revalidate();
        panelGrafik.repaint();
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
        Map<String, Double> omzetBarang = new LinkedHashMap<>();
        Map<String, Double> labaBarang = new LinkedHashMap<>();
        Map<String, Double> hppBarang = new LinkedHashMap<>();
        Map<String, Double> hargaBeliSnapshot = new LinkedHashMap<>();
        Map<String, Double> hargaJualSnapshot = new LinkedHashMap<>();
        Map<String, String> namaBarang = new LinkedHashMap<>();
        Map<String, Integer> transaksiPerMetode = new LinkedHashMap<>();
        Map<String, Double> omzetPerMetode = new LinkedHashMap<>();

        for (Transaksi t : terpilih) {
            totalPenjualan += t.getTotalAkhir();
            totalDiskon += t.getDiskon();
            String metode = t.getPembayaran() != null
                ? t.getPembayaran().getMetode() : "Tidak diketahui";
            transaksiPerMetode.merge(metode, 1, Integer::sum);
            omzetPerMetode.merge(metode, t.getTotalAkhir(), Double::sum);

            for (DetailTransaksi d : t.getDaftarDetail()) {
                String kode = d.getBarang().getKodeBarang();
                double hargaBeli = d.getHargaBeli();
                double hargaJual = d.getHargaSatuan();
                namaBarang.put(kode, d.getBarang().getNamaBarang());
                jumlahTerjual.merge(kode, d.getJumlah(), Integer::sum);
                omzetBarang.merge(kode, d.getSubtotal(), Double::sum);
                hppBarang.merge(kode, hargaBeli * d.getJumlah(), Double::sum);
                labaBarang.merge(kode, (hargaJual - hargaBeli) * d.getJumlah(), Double::sum);
                hargaBeliSnapshot.put(kode, hargaBeli);
                hargaJualSnapshot.put(kode, hargaJual);
                labaKotor += (hargaJual - hargaBeli) * d.getJumlah();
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
                String kode = d.getBarang().getKodeBarang();
                // Refund mengurangi omzet dan laba; barang baik kembali ke stok
                // sehingga harga belinya tidak lagi menjadi beban.
                labaKotor -= d.getSubtotal();
                omzetBarang.merge(kode, -d.getSubtotal(), Double::sum);
                jumlahTerjual.merge(kode, -d.getJumlah(), Integer::sum);
                if (d.getKondisi() == DetailRetur.Kondisi.BAIK) {
                    double hargaBeli = hargaBeliSnapshot.getOrDefault(kode,
                        d.getBarang().getHargaBeli());
                    labaKotor += hargaBeli * d.getJumlah();
                    hppBarang.merge(kode, -(hargaBeli * d.getJumlah()), Double::sum);
                    labaBarang.merge(kode, -(d.getSubtotal() - hargaBeli * d.getJumlah()),
                        Double::sum);
                } else {
                    labaBarang.merge(kode, -d.getSubtotal(), Double::sum);
                }
            }
        }

        double utang = 0;
        int poAktif = 0;
        for (PesananPembelian p : daftarPesanan) {
            if (p.getStatus() == PesananPembelian.Status.DIPESAN) {
                poAktif++;
            }
            if (p.getStatus() == PesananPembelian.Status.DITERIMA
                && "UTANG".equalsIgnoreCase(p.getMetodePembayaran()) && !p.isDibayar()) {
                utang += p.getTotalDiterima();
            }
        }

        lblTotalTransaksi.setText(String.valueOf(terpilih.size()));
        lblTotalPenjualan.setText("Rp " + Struk.formatRupiah(totalPenjualan));
        lblTotalDiskon.setText("Rp " + Struk.formatRupiah(totalDiskon));
        lblLabaKotor.setText("Rp " + Struk.formatRupiah(labaKotor));
        lblTotalRetur.setText("Rp " + Struk.formatRupiah(totalRetur));
        lblTotalKerugian.setText("Rp " + Struk.formatRupiah(totalKerugian));
        lblUtang.setText("Rp " + Struk.formatRupiah(utang));
        lblPoAktif.setText(String.valueOf(poAktif));
        lblPeriodeAktif.setText("Periode: " + periodeLabel()
            + "  •  " + terpilih.size() + " transaksi"
            + (batas != null ? " sejak " + batas.format(TGL) : ""));

        modelMetode.setRowCount(0);
        for (Map.Entry<String, Integer> e : transaksiPerMetode.entrySet()) {
            modelMetode.addRow(new Object[]{
                e.getKey(),
                e.getValue(),
                "Rp " + Struk.formatRupiah(omzetPerMetode.getOrDefault(e.getKey(), 0.0))
            });
        }
        if (modelMetode.getRowCount() == 0) {
            modelMetode.addRow(new Object[]{"Belum ada transaksi", 0, "Rp 0"});
        }

        List<Map.Entry<String, Integer>> urutan = new ArrayList<>(jumlahTerjual.entrySet());
        urutan.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));
        modelTerlaris.setRowCount(0);
        for (Map.Entry<String, Integer> e : urutan) {
            if (e.getValue() <= 0) {
                continue;
            }
            modelTerlaris.addRow(new Object[]{
                e.getKey(),
                namaBarang.getOrDefault(e.getKey(), "-"),
                e.getValue(),
                "Rp " + Struk.formatRupiah(omzetBarang.getOrDefault(e.getKey(), 0.0)),
                "Rp " + Struk.formatRupiah(labaBarang.getOrDefault(e.getKey(), 0.0))
            });
            if (modelTerlaris.getRowCount() >= 10) {
                break;
            }
        }
        if (modelTerlaris.getRowCount() == 0) {
            modelTerlaris.addRow(new Object[]{"-", "Belum ada penjualan", 0, "Rp 0", "Rp 0"});
        }
        perbaruiGrafik(urutan, namaBarang);

        modelLaba.setRowCount(0);
        for (Map.Entry<String, Integer> e : urutan) {
            String kode = e.getKey();
            if (e.getValue() <= 0) {
                continue;
            }
            double omzet = omzetBarang.getOrDefault(kode, 0.0);
            double hpp = hppBarang.getOrDefault(kode, 0.0);
            double laba = labaBarang.getOrDefault(kode, 0.0);
            double margin = omzet > 0 ? laba / omzet * 100 : 0;
            String hb = hargaBeliSnapshot.containsKey(kode)
                ? "Rp " + Struk.formatRupiah(hargaBeliSnapshot.get(kode))
                : "-";
            String hj = hargaJualSnapshot.containsKey(kode)
                ? "Rp " + Struk.formatRupiah(hargaJualSnapshot.get(kode))
                : "-";
            modelLaba.addRow(new Object[]{
                kode,
                namaBarang.getOrDefault(kode, "-"),
                e.getValue(),
                hb,
                hj,
                "Rp " + Struk.formatRupiah(omzet),
                "Rp " + Struk.formatRupiah(hpp),
                "Rp " + Struk.formatRupiah(laba),
                String.format(ID, "%.1f%%", margin)
            });
        }
        if (modelLaba.getRowCount() == 0) {
            modelLaba.addRow(new Object[]{"-", "Belum ada penjualan", 0, "-", "-",
                "Rp 0", "Rp 0", "Rp 0", "0.0%"});
        }

        modelStokMenipis.setRowCount(0);
        for (Barang b : daftarBarang) {
            if (b.isAktif() && b.isStokMenipis()) {
                modelStokMenipis.addRow(new Object[]{
                    b.getKodeBarang(), b.getNamaBarang(), b.getStok(),
                    b.getStokMinimum(),
                    Math.max(1, b.getStokMinimum() - b.getStok()),
                    "Rp " + Struk.formatRupiah(b.getHargaBeli())
                });
            }
        }
        if (modelStokMenipis.getRowCount() == 0) {
            modelStokMenipis.addRow(new Object[]{"-", "Semua stok aman", "-", "-", "-", "-"});
        }
    }

    private String periodeLabel() {
        String pilihan = (String) cmbPeriode.getSelectedItem();
        if (pilihan == null) {
            return "Semua";
        }
        if (pilihan.startsWith("Harian")) return "Harian";
        if (pilihan.startsWith("Mingguan")) return "Mingguan";
        if (pilihan.startsWith("Bulanan")) return "Bulanan";
        return "Semua";
    }

    private LocalDate batasPeriode() {
        String pilihan = (String) cmbPeriode.getSelectedItem();
        if (pilihan != null) {
            if (pilihan.startsWith("Harian")) {
                return LocalDate.now();
            }
            if (pilihan.startsWith("Mingguan")) {
                return LocalDate.now().minusDays(6);
            }
            if (pilihan.startsWith("Bulanan")) {
                return LocalDate.now().minusDays(29);
            }
        }
        return null;
    }

    private void eksporCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Ekspor Laporan ke CSV");
        chooser.setSelectedFile(new File("laporan-sinarmart-"
            + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + ".csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".csv")) {
            file = new File(file.getParentFile(), file.getName() + ".csv");
        }
        try (BufferedWriter w = new BufferedWriter(new OutputStreamWriter(
                new FileOutputStream(file), StandardCharsets.UTF_8))) {
            w.write("Laporan Penjualan Toko Sinar Mart");
            w.newLine();
            w.write("Periode," + periodeLabel());
            w.newLine();
            w.write("Diekspor," + LocalDate.now().format(TGL));
            w.newLine();
            w.newLine();

            w.write("Ringkasan");
            w.newLine();
            w.write("Omzet," + lblTotalPenjualan.getText());
            w.newLine();
            w.write("Transaksi," + lblTotalTransaksi.getText());
            w.newLine();
            w.write("Laba Kotor," + lblLabaKotor.getText());
            w.newLine();
            w.write("Diskon," + lblTotalDiskon.getText());
            w.newLine();
            w.write("Retur," + lblTotalRetur.getText());
            w.newLine();
            w.write("Kerugian Retur," + lblTotalKerugian.getText());
            w.newLine();
            w.write("Utang Toko ke Pemasok," + lblUtang.getText());
            w.newLine();
            w.newLine();

            tulisCsv(w, "Komposisi Metode Bayar", modelMetode);
            w.newLine();
            tulisCsv(w, "Produk Terlaris", modelTerlaris);
            w.newLine();
            tulisCsv(w, "Laba Kotor per Barang", modelLaba);
            w.newLine();
            tulisCsv(w, "Analisis Stok Menipis", modelStokMenipis);

            JOptionPane.showMessageDialog(this,
                "Laporan diekspor ke:\n" + file.getAbsolutePath(),
                "Ekspor Berhasil", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                "Gagal mengekspor laporan: " + ex.getMessage(),
                "Ekspor Gagal", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void tulisCsv(BufferedWriter w, String judul, DefaultTableModel model)
            throws Exception {
        w.write(judul);
        w.newLine();
        for (int c = 0; c < model.getColumnCount(); c++) {
            if (c > 0) w.write(",");
            w.write(escapeCsv(model.getColumnName(c)));
        }
        w.newLine();
        for (int r = 0; r < model.getRowCount(); r++) {
            for (int c = 0; c < model.getColumnCount(); c++) {
                if (c > 0) w.write(",");
                Object v = model.getValueAt(r, c);
                w.write(escapeCsv(v == null ? "" : String.valueOf(v)));
            }
            w.newLine();
        }
    }

    private static String escapeCsv(String teks) {
        String hasil = teks.replace("\"", "\"\"");
        if (hasil.contains(",") || hasil.contains("\"") || hasil.contains("\n")) {
            return "\"" + hasil + "\"";
        }
        return hasil;
    }

    private void cetak() {
        StringBuilder sb = new StringBuilder();
        sb.append("TOKO SINAR MART\n");
        sb.append("Laporan Penjualan - ").append(periodeLabel()).append("\n");
        sb.append("Dicetak: ").append(LocalDate.now().format(TGL)).append("\n");
        sb.append("==============================================\n");
        sb.append(String.format("%-24s %s%n", "Omzet", lblTotalPenjualan.getText()));
        sb.append(String.format("%-24s %s%n", "Transaksi", lblTotalTransaksi.getText()));
        sb.append(String.format("%-24s %s%n", "Laba Kotor", lblLabaKotor.getText()));
        sb.append(String.format("%-24s %s%n", "Diskon", lblTotalDiskon.getText()));
        sb.append(String.format("%-24s %s%n", "Retur", lblTotalRetur.getText()));
        sb.append(String.format("%-24s %s%n", "Kerugian Retur", lblTotalKerugian.getText()));
        sb.append(String.format("%-24s %s%n", "Utang Toko ke Pemasok", lblUtang.getText()));
        sb.append("\nMETODE PEMBAYARAN\n");
        for (int r = 0; r < modelMetode.getRowCount(); r++) {
            sb.append(String.format("%-18s %3s  %s%n",
                modelMetode.getValueAt(r, 0), modelMetode.getValueAt(r, 1),
                modelMetode.getValueAt(r, 2)));
        }
        sb.append("\nPRODUK TERLARIS\n");
        for (int r = 0; r < modelTerlaris.getRowCount(); r++) {
            sb.append(String.format("%-28s %5s  %s%n",
                modelTerlaris.getValueAt(r, 1), modelTerlaris.getValueAt(r, 2),
                modelTerlaris.getValueAt(r, 3)));
        }
        sb.append("\nLABA KOTOR PER BARANG\n");
        for (int r = 0; r < modelLaba.getRowCount(); r++) {
            sb.append(String.format("%-24s %5s  laba %-15s margin %s%n",
                modelLaba.getValueAt(r, 1), modelLaba.getValueAt(r, 2),
                modelLaba.getValueAt(r, 7), modelLaba.getValueAt(r, 8)));
        }
        sb.append("\nSTOK MENIPIS\n");
        for (int r = 0; r < modelStokMenipis.getRowCount(); r++) {
            sb.append(String.format("%-28s stok %s / min %s%n",
                modelStokMenipis.getValueAt(r, 1), modelStokMenipis.getValueAt(r, 2),
                modelStokMenipis.getValueAt(r, 3)));
        }

        JTextArea area = new JTextArea(sb.toString());
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        area.setLineWrap(false);
        area.setSize(560, 780);
        try {
            boolean sukses = area.print(null, null, true, null, null, true);
            if (sukses) {
                JOptionPane.showMessageDialog(this, "Laporan dikirim ke printer",
                    "Cetak", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (PrinterException ex) {
            JOptionPane.showMessageDialog(this,
                "Gagal mencetak: " + ex.getMessage(),
                "Cetak Gagal", JOptionPane.ERROR_MESSAGE);
        }
    }
}