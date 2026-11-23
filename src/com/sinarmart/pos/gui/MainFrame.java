package com.sinarmart.pos.gui;

import com.sinarmart.pos.model.*;
import com.sinarmart.pos.service.*;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Jendela Utama Aplikasi Kasir Toko Sinar Mart.
 * Mengintegrasikan Header Shift, Indikator Jaringan, Kasir POS, dan Riwayat Transaksi.
 */
public class MainFrame extends JFrame {
    private final File fileBarang;
    private final File fileTransaksi;
    private final File fileShift;
    private final String folderStruk;

    private final List<Barang> daftarBarang;
    private final List<Transaksi> daftarTransaksiLokal;
    private final List<Shift> daftarShift;

    private final LayananServer server;
    private final AntreanKirim antrean;
    private final SinkronisasiService syncService;

    private Shift shiftAktif;
    private final JLabel lblShiftInfo;
    private final JButton btnAksiShift;
    private IndikatorKoneksiBar koneksiBar;
    private KasirPanel kasirPanel;
    private RiwayatPanel riwayatPanel;
    private final JTabbedPane tabbedPane;

    public MainFrame(String baseDir) {
        super("Toko Sinar Mart - Aplikasi Kasir Desktop POS (XI RPL)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1100, 720);
        setMinimumSize(new Dimension(950, 600));
        setLocationRelativeTo(null);

        // Path berkas
        this.fileBarang = new File(baseDir, "data/barang.json");
        this.fileTransaksi = new File(baseDir, "data/transaksi_lokal.json");
        this.fileShift = new File(baseDir, "data/shift.json");
        this.folderStruk = baseDir + "/data/struk";

        // Inisialisasi data
        this.daftarBarang = PenyimpananLokal.muatBarang(fileBarang);
        this.daftarTransaksiLokal = new ArrayList<>();
        this.daftarShift = new ArrayList<>();

        // Inisialisasi Service
        this.server = new LayananServer();
        this.antrean = new AntreanKirim();
        this.syncService = new SinkronisasiService(antrean, server, daftarTransaksiLokal, fileTransaksi);

        // Susun Layout Utama
        JPanel rootPanel = new JPanel(new BorderLayout());

        // 1. Header Atas
        JPanel pnlHeader = new JPanel(new BorderLayout());
        pnlHeader.setBackground(new Color(24, 43, 73));
        pnlHeader.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));

        JLabel lblLogo = new JLabel("TOKO SINAR MART");
        lblLogo.setFont(new Font("SansSerif", Font.BOLD, 18));
        lblLogo.setForeground(Color.WHITE);

        JLabel lblSub = new JLabel("Jl. Mawar No. 12, Kota Contoh | Sistem Kasir POS & Sinkronisasi Jaringan");
        lblSub.setFont(new Font("SansSerif", Font.PLAIN, 11));
        lblSub.setForeground(new Color(180, 200, 225));

        JPanel pnlTitle = new JPanel(new GridLayout(2, 1));
        pnlTitle.setOpaque(false);
        pnlTitle.add(lblLogo);
        pnlTitle.add(lblSub);

        JPanel pnlShiftStatus = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        pnlShiftStatus.setOpaque(false);

        lblShiftInfo = new JLabel("Shift: Belum Dibuka");
        lblShiftInfo.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblShiftInfo.setForeground(Color.WHITE);

        btnAksiShift = new JButton("Buka Shift");
        btnAksiShift.setFocusPainted(false);
        btnAksiShift.setBackground(new Color(46, 139, 87));
        btnAksiShift.setForeground(Color.WHITE);
        btnAksiShift.addActionListener(e -> kelolaShift());

        pnlShiftStatus.add(lblShiftInfo);
        pnlShiftStatus.add(btnAksiShift);

        pnlHeader.add(pnlTitle, BorderLayout.WEST);
        pnlHeader.add(pnlShiftStatus, BorderLayout.EAST);

        // Inisialisasi Panel Bawah & Tengah terlebih dahulu
        riwayatPanel = new RiwayatPanel(daftarTransaksiLokal, syncService, folderStruk);

        kasirPanel = new KasirPanel(daftarBarang, daftarTransaksiLokal, antrean, syncService,
                                   fileBarang, fileTransaksi, folderStruk, (trx) -> {
            if (koneksiBar != null) koneksiBar.perbaruiTampilan();
            if (riwayatPanel != null) riwayatPanel.perbaruiTabel();
        });

        // 2. Bar Indikator Jaringan & Simulasi
        koneksiBar = new IndikatorKoneksiBar(server, antrean, syncService);
        syncService.addListener((terkirim, sisa) -> {
            if (koneksiBar != null) koneksiBar.perbaruiTampilan();
            if (riwayatPanel != null) riwayatPanel.perbaruiTabel();
        });

        JPanel pnlTop = new JPanel(new BorderLayout());
        pnlTop.add(pnlHeader, BorderLayout.NORTH);
        pnlTop.add(koneksiBar, BorderLayout.SOUTH);
        rootPanel.add(pnlTop, BorderLayout.NORTH);

        // 3. Tabbed Pane Tengah
        tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("SansSerif", Font.BOLD, 12));

        tabbedPane.addTab("Kasir Penjualan (POS)", kasirPanel);
        tabbedPane.addTab("Riwayat Transaksi Lokal", riwayatPanel);
        rootPanel.add(tabbedPane, BorderLayout.CENTER);

        setContentPane(rootPanel);

        // Jalankan Buka Shift otomatis saat aplikasi pertama kali tampil
        SwingUtilities.invokeLater(this::bukaShiftPertama);
    }

    private void bukaShiftPertama() {
        if (shiftAktif == null) {
            kelolaShift();
        }
    }

    private void kelolaShift() {
        if (shiftAktif == null || !shiftAktif.isAktif()) {
            // Aturan 9: Buka shift baru
            BukaShiftDialog dialog = new BukaShiftDialog(this, daftarShift.size() + 1);
            dialog.setVisible(true);
            Shift baru = dialog.getShiftDibuat();
            if (baru != null) {
                shiftAktif = baru;
                daftarShift.add(shiftAktif);
                kasirPanel.setShiftAktif(shiftAktif);
                perbaruiHeaderShift();
                try {
                    PenyimpananLokal.simpanShift(fileShift, daftarShift);
                } catch (Exception ignored) {}
            }
        } else {
            // Tutup shift aktif
            TutupShiftDialog dialog = new TutupShiftDialog(this, shiftAktif);
            dialog.setVisible(true);
            if (dialog.isShiftDitutup()) {
                try {
                    PenyimpananLokal.simpanShift(fileShift, daftarShift);
                } catch (Exception ignored) {}
                shiftAktif = null;
                kasirPanel.setShiftAktif(null);
                perbaruiHeaderShift();
                JOptionPane.showMessageDialog(this, 
                    "Shift kasir telah berhasil ditutup dan dikunci.\nSilakan buka shift baru untuk transaksi berikutnya.",
                    "Shift Ditutup", JOptionPane.INFORMATION_MESSAGE);
            }
        }
    }

    private void perbaruiHeaderShift() {
        if (shiftAktif != null && shiftAktif.isAktif()) {
            lblShiftInfo.setText(String.format("Shift: %s (%s) | Modal: Rp %s",
                shiftAktif.getIdShift(), shiftAktif.getNamaKasir(), Struk.formatRupiah(shiftAktif.getModalAwal())));
            btnAksiShift.setText("Tutup Shift");
            btnAksiShift.setBackground(new Color(205, 38, 38));
        } else {
            lblShiftInfo.setText("Shift: Belum Ada Shift Terbuka");
            btnAksiShift.setText("Buka Shift Baru");
            btnAksiShift.setBackground(new Color(46, 139, 87));
        }
    }
}
