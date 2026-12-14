package com.sinarmart.pos.gui;

import com.sinarmart.pos.model.*;
import com.sinarmart.pos.service.*;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class MainFrame extends JFrame {
    private final String baseDir;
    private final File fileBarang;
    private final File fileTransaksi;
    private final File fileShift;
    private final String folderStruk;

    private final List<Barang> daftarBarang;
    private final List<Transaksi> daftarTransaksiLokal;
    private final List<Shift> daftarShift;
    private final List<Pemasok> daftarPemasok;
    private final List<PesananPembelian> daftarPesanan;
    private final List<Retur> daftarRetur;

    private final LayananServer server;
    private final AntreanKirim antrean;
    private final SinkronisasiService syncService;
    private final Pengguna pengguna;
    private final Peran peran;
    private final String namaKasirLogin;

    private Shift shiftAktif;
    private final JLabel lblShiftInfo;
    private final JButton btnAksiShift;
    private final JButton btnLogout;
    private IndikatorKoneksiBar koneksiBar;
    private KasirPanel kasirPanel;
    private RiwayatPanel riwayatPanel;
    private BarangPanel barangPanel;
    private PengadaanPanel pengadaanPanel;
    private ReturPanel returPanel;
    private LaporanPanel laporanPanel;
    private PemasokPanel pemasokPanel;
    private final JTabbedPane tabbedPane;

    public MainFrame(String baseDir) {
        this(baseDir, null);
    }

    public MainFrame(String baseDir, Pengguna pengguna) {
        super("Toko Sinar Mart - " + (pengguna != null ? pengguna.getPeran().getLabel() : "Kasir"));
        this.baseDir = baseDir;
        this.pengguna = pengguna;
        this.peran = pengguna != null ? pengguna.getPeran() : Peran.KASIR;
        this.namaKasirLogin = pengguna != null ? pengguna.getNama() : "Rina";
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1050, 700);
        setMinimumSize(new Dimension(900, 580));
        setLocationRelativeTo(null);

        this.fileBarang = new File(baseDir, "data/barang.json");
        this.fileTransaksi = new File(baseDir, "data/transaksi_lokal.json");
        this.fileShift = new File(baseDir, "data/shift.json");
        this.folderStruk = baseDir + "/data/struk";

        this.daftarBarang = new ArrayList<>();
        this.daftarTransaksiLokal = new ArrayList<>();
        this.daftarShift = new ArrayList<>();
        this.daftarPemasok = new ArrayList<>();
        this.daftarPesanan = new ArrayList<>();
        this.daftarRetur = new ArrayList<>();

        // Inisialisasi database MySQL. Bila tabel barang masih kosong,
        // isi awal diambil dari data/barang.json (seed sekali saja).
        DatabaseLokal.inisialisasi(baseDir);
        if (DatabaseLokal.jumlahBarang() == 0) {
            List<Barang> seed = PenyimpananLokal.muatBarang(fileBarang);
            if (!seed.isEmpty()) {
                DatabaseLokal.simpanBarang(seed);
            }
        }
        daftarBarang.addAll(DatabaseLokal.muatBarang());
        daftarTransaksiLokal.addAll(DatabaseLokal.muatTransaksi(daftarBarang));
        daftarShift.addAll(DatabaseLokal.muatShift());
        daftarPemasok.addAll(DatabaseLokal.muatPemasok());
        PengadaanService.siapkanPemasokBawaan(daftarPemasok);
        daftarPesanan.addAll(DatabaseLokal.muatPesanan(daftarBarang));
        daftarRetur.addAll(DatabaseLokal.muatRetur(daftarBarang));

        this.server = new LayananServer();
        this.antrean = new AntreanKirim();

        // Transaksi yang masih berstatus menunggu kirim dimasukkan lagi ke antrean.
        for (Transaksi t : daftarTransaksiLokal) {
            if (t.getStatusKirim() == Transaksi.StatusKirim.MENUNGGU_KIRIM) {
                antrean.enqueue(t);
            }
        }

        this.syncService = new SinkronisasiService(antrean, server, daftarTransaksiLokal);

        JPanel rootPanel = new JPanel(new BorderLayout());

        JPanel pnlHeader = new JPanel(new BorderLayout());
        pnlHeader.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));

        JLabel lblLogo = new JLabel("TOKO SINAR MART");
        JLabel lblSub = new JLabel("Jl. Mawar No. 12, Kota Contoh | Sistem Kasir POS");
        JLabel lblLogin = new JLabel("Login: " + namaKasirLogin
            + (pengguna != null
                ? " (" + pengguna.getUsername() + ") - " + peran.getLabel()
                : " - " + peran.getLabel()));
        lblLogin.setForeground(Color.GRAY);

        JPanel pnlTitle = new JPanel(new GridLayout(3, 1));
        pnlTitle.add(lblLogo);
        pnlTitle.add(lblSub);
        pnlTitle.add(lblLogin);

        JPanel pnlShiftStatus = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));

        lblShiftInfo = new JLabel("Shift: Belum Dibuka");

        btnAksiShift = new JButton("Buka Shift");
        btnAksiShift.addActionListener(e -> kelolaShift());

        btnLogout = new JButton("Logout");
        btnLogout.setToolTipText("Keluar dari akun dan kembali ke halaman login");
        btnLogout.addActionListener(e -> logout());

        if (peran.bolehJual()) {
            pnlShiftStatus.add(lblShiftInfo);
            pnlShiftStatus.add(btnAksiShift);
        }
        pnlShiftStatus.add(btnLogout);

        pnlHeader.add(pnlTitle, BorderLayout.WEST);
        pnlHeader.add(pnlShiftStatus, BorderLayout.EAST);

        riwayatPanel = new RiwayatPanel(daftarTransaksiLokal, syncService, folderStruk);

        kasirPanel = new KasirPanel(daftarBarang, daftarTransaksiLokal, antrean, syncService,
                                   fileBarang, fileTransaksi, folderStruk, (trx) -> {
            if (koneksiBar != null) koneksiBar.perbaruiTampilan();
            if (riwayatPanel != null) riwayatPanel.perbaruiTabel();
            if (returPanel != null) returPanel.perbaruiTabel();
            if (laporanPanel != null) laporanPanel.perbarui();
        });

        koneksiBar = new IndikatorKoneksiBar(server, antrean, syncService);
        syncService.addListener((terkirim, sisa) -> {
            if (koneksiBar != null) koneksiBar.perbaruiTampilan();
            if (riwayatPanel != null) riwayatPanel.perbaruiTabel();
            if (laporanPanel != null) laporanPanel.perbarui();
            if (pemasokPanel != null) pemasokPanel.perbaruiData();
        });

        JPanel pnlTop = new JPanel(new BorderLayout());
        pnlTop.add(pnlHeader, BorderLayout.NORTH);
        pnlTop.add(koneksiBar, BorderLayout.SOUTH);
        rootPanel.add(pnlTop, BorderLayout.NORTH);

        tabbedPane = new JTabbedPane();

        if (peran.bolehJual()) {
            tabbedPane.addTab("Kasir Penjualan", kasirPanel);
            tabbedPane.addTab("Riwayat Transaksi", riwayatPanel);
            returPanel = new ReturPanel(daftarTransaksiLokal, daftarBarang, daftarRetur,
                peran, namaKasirLogin, folderStruk, () -> {
                    if (kasirPanel != null) kasirPanel.perbaruiKatalog();
                    if (barangPanel != null) barangPanel.perbaruiData();
                    if (pengadaanPanel != null) pengadaanPanel.perbaruiSemua();
                    if (laporanPanel != null) laporanPanel.perbarui();
                });
            tabbedPane.addTab("Retur Barang", returPanel);
        }

        if (peran.bolehKelolaBarang()) {
            barangPanel = new BarangPanel(daftarBarang, peran, () -> {
                if (kasirPanel != null) kasirPanel.perbaruiKatalog();
                if (pengadaanPanel != null) pengadaanPanel.perbaruiSemua();
                if (laporanPanel != null) laporanPanel.perbarui();
            });
            tabbedPane.addTab("Kelola Barang", barangPanel);

            pengadaanPanel = new PengadaanPanel(daftarBarang, daftarPemasok, daftarPesanan,
                peran, () -> {
                if (kasirPanel != null) kasirPanel.perbaruiKatalog();
                if (barangPanel != null) barangPanel.perbaruiData();
                if (laporanPanel != null) laporanPanel.perbarui();
            });
            tabbedPane.addTab("Pengadaan", pengadaanPanel);
        }

        if (peran.bolehLihatLaporan()) {
            laporanPanel = new LaporanPanel(daftarBarang, daftarTransaksiLokal,
                daftarRetur, daftarPesanan);
            tabbedPane.addTab("Laporan", laporanPanel);
        }

        if (peran.bolehLihatPesananSendiri()) {
            String idPemasok = pengguna != null ? pengguna.getIdPemasok() : null;
            String namaPemasok = namaPemasok(idPemasok);
            pemasokPanel = new PemasokPanel(daftarPesanan, idPemasok, namaPemasok);
            tabbedPane.addTab("Pesanan Pemasok", pemasokPanel);
        }

        rootPanel.add(tabbedPane, BorderLayout.CENTER);
        setJMenuBar(buatMenu());

        if (peran.bolehJual()) {
            for (Shift s : daftarShift) {
                if (s.isAktif() && s.getNamaKasir().equalsIgnoreCase(namaKasirLogin)) {
                    shiftAktif = s;
                    break;
                }
            }
            if (shiftAktif != null) {
                kasirPanel.setShiftAktif(shiftAktif);
                perbaruiHeaderShift();
            }
        }

        setContentPane(rootPanel);
        if (peran == Peran.KASIR) {
            SwingUtilities.invokeLater(this::bukaShiftPertama);
        }
    }

    private void bukaShiftPertama() {
        if (shiftAktif == null) {
            kelolaShift();
        }
    }

    /** Menu sederhana untuk navigasi dan pengujian proteksi hak akses. */
    private JMenuBar buatMenu() {
        JMenuBar bar = new JMenuBar();
        JMenu menu = new JMenu("Menu");
        menu.add(itemMenu("Transaksi Kasir", "Kasir Penjualan"));
        menu.add(itemMenu("Riwayat Transaksi", "Riwayat Transaksi"));
        menu.add(itemMenu("Retur Barang", "Retur Barang"));
        menu.addSeparator();
        menu.add(itemMenu("Kelola Barang", "Kelola Barang"));
        menu.add(itemMenu("Pengadaan", "Pengadaan"));
        menu.add(itemMenu("Pesanan Pemasok", "Pesanan Pemasok"));
        menu.add(itemMenu("Laporan", "Laporan"));
        menu.addSeparator();

        JMenuItem shift = new JMenuItem("Buka/Tutup Shift");
        shift.addActionListener(e -> {
            if (peran.bolehJual()) {
                kelolaShift();
            } else {
                tolakAkses();
            }
        });
        menu.add(shift);

        JMenuItem keluar = new JMenuItem("Logout");
        keluar.addActionListener(e -> logout());
        menu.add(keluar);

        bar.add(menu);
        return bar;
    }

    private String namaPemasok(String idPemasok) {
        if (idPemasok != null) {
            for (Pemasok p : daftarPemasok) {
                if (idPemasok.equalsIgnoreCase(p.getIdPemasok())) {
                    return p.getNama();
                }
            }
        }
        return pengguna != null ? pengguna.getNama() : null;
    }

    private JMenuItem itemMenu(String label, String judulTab) {
        JMenuItem item = new JMenuItem(label);
        item.addActionListener(e -> bukaModul(judulTab));
        return item;
    }

    private void bukaModul(String judulTab) {
        for (int i = 0; i < tabbedPane.getTabCount(); i++) {
            if (tabbedPane.getTitleAt(i).equals(judulTab)) {
                tabbedPane.setSelectedIndex(i);
                return;
            }
        }
        tolakAkses();
    }

    private void tolakAkses() {
        JOptionPane.showMessageDialog(this,
            "Akses Ditolak: Anda tidak memiliki wewenang untuk membuka modul ini",
            "Akses Ditolak", JOptionPane.ERROR_MESSAGE);
    }

    private void kelolaShift() {
        if (shiftAktif == null || !shiftAktif.isAktif()) {
            BukaShiftDialog dialog = new BukaShiftDialog(this, daftarShift.size() + 1,
                pengguna != null ? pengguna.getNama() : null);
            dialog.setVisible(true);
            Shift baru = dialog.getShiftDibuat();
            if (baru != null) {
                try {
                    Shift.validasiBukaShift(daftarShift, baru.getNamaKasir());
                    // Cek ulang ke database: menutup celah bila aplikasi
                    // dijalankan lebih dari satu instance.
                    if (DatabaseLokal.adaShiftAktif(baru.getNamaKasir())) {
                        throw new IllegalStateException(
                            "Kasir \"" + baru.getNamaKasir().trim()
                            + "\" sudah memiliki shift aktif. Tutup shift terlebih dahulu.");
                    }
                } catch (RuntimeException ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage(),
                        "Pembukaan Shift Ditolak", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                shiftAktif = baru;
                daftarShift.add(shiftAktif);
                kasirPanel.setShiftAktif(shiftAktif);
                perbaruiHeaderShift();
                try {
                    DatabaseLokal.simpanShift(daftarShift);
                } catch (Exception ignored) {}
            }
        } else {
            TutupShiftDialog dialog = new TutupShiftDialog(this, shiftAktif);
            dialog.setVisible(true);
            if (dialog.isShiftDitutup()) {
                try {
                    DatabaseLokal.simpanShift(daftarShift);
                } catch (Exception ignored) {}
                shiftAktif = null;
                kasirPanel.setShiftAktif(null);
                perbaruiHeaderShift();
                JOptionPane.showMessageDialog(this,
                    "Shift kasir telah ditutup",
                    "Shift Ditutup", JOptionPane.INFORMATION_MESSAGE);
            }
        }
    }

    /**
     * Menutup sesi saat ini dan kembali ke dialog login tanpa mematikan aplikasi.
     */
    private void logout() {
        int jawab = JOptionPane.showConfirmDialog(this,
            "Logout dari akun \"" + namaKasirLogin + "\" dan kembali ke halaman login?",
            "Konfirmasi Logout", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (jawab != JOptionPane.YES_OPTION) {
            return;
        }

        if (shiftAktif != null && shiftAktif.isAktif()) {
            int pilihan = JOptionPane.showConfirmDialog(this,
                "Masih ada shift aktif (" + shiftAktif.getIdShift() + ").\n"
                + "Tutup shift sekarang sebelum logout?",
                "Shift Masih Aktif", JOptionPane.YES_NO_CANCEL_OPTION,
                JOptionPane.WARNING_MESSAGE);
            if (pilihan == JOptionPane.CANCEL_OPTION) {
                return;
            }
            if (pilihan == JOptionPane.YES_OPTION) {
                TutupShiftDialog dialog = new TutupShiftDialog(this, shiftAktif);
                dialog.setVisible(true);
                if (!dialog.isShiftDitutup()) {
                    return;
                }
                shiftAktif = null;
                if (kasirPanel != null) kasirPanel.setShiftAktif(null);
            }
        }

        try {
            DatabaseLokal.simpanShift(daftarShift);
        } catch (RuntimeException ignored) {}

        dispose();

        LoginDialog login = new LoginDialog(null);
        login.setVisible(true);
        Pengguna penggunaBaru = login.getPengguna();
        if (penggunaBaru == null) {
            System.exit(0);
            return;
        }

        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame(baseDir, penggunaBaru);
            frame.setVisible(true);
        });
    }

    private void perbaruiHeaderShift() {
        if (shiftAktif != null && shiftAktif.isAktif()) {
            lblShiftInfo.setText(String.format("Shift: %s (%s) | Modal: Rp %s",
                shiftAktif.getIdShift(), shiftAktif.getNamaKasir(), Struk.formatRupiah(shiftAktif.getModalAwal())));
            btnAksiShift.setText("Tutup Shift");
        } else {
            lblShiftInfo.setText("Shift: Belum Ada Shift");
            btnAksiShift.setText("Buka Shift");
        }
    }
}