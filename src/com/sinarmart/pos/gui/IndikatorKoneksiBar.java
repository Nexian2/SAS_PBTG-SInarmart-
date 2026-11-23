package com.sinarmart.pos.gui;

import com.sinarmart.pos.service.AntreanKirim;
import com.sinarmart.pos.service.LayananServer;
import com.sinarmart.pos.service.SinkronisasiService;

import javax.swing.*;
import java.awt.*;

public class IndikatorKoneksiBar extends JPanel {
    private final LayananServer server;
    private final AntreanKirim antrean;
    private final SinkronisasiService syncService;

    private final JLabel lblStatus;
    private final JLabel lblAntrean;
    private final JButton btnToggleKoneksi;
    private final JButton btnSinkron;

    public IndikatorKoneksiBar(LayananServer server, AntreanKirim antrean, SinkronisasiService syncService) {
        this.server = server;
        this.antrean = antrean;
        this.syncService = syncService;

        setLayout(new BorderLayout(10, 0));
        setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(210, 210, 210)),
            BorderFactory.createEmptyBorder(6, 12, 6, 12)
        ));
        setBackground(new Color(245, 247, 250));

        JPanel pnlStatus = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        pnlStatus.setOpaque(false);

        lblStatus = new JLabel();
        lblStatus.setFont(new Font("SansSerif", Font.BOLD, 12));

        lblAntrean = new JLabel();
        lblAntrean.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblAntrean.setForeground(new Color(100, 100, 100));

        pnlStatus.add(lblStatus);
        pnlStatus.add(new JSeparator(SwingConstants.VERTICAL));
        pnlStatus.add(lblAntrean);

        JPanel pnlAksi = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pnlAksi.setOpaque(false);

        btnToggleKoneksi = new JButton();
        btnToggleKoneksi.setFocusPainted(false);
        btnToggleKoneksi.setFont(new Font("SansSerif", Font.PLAIN, 11));
        btnToggleKoneksi.addActionListener(e -> toggleKoneksi());

        btnSinkron = new JButton("Sinkronkan Antrean");
        btnSinkron.setFocusPainted(false);
        btnSinkron.setFont(new Font("SansSerif", Font.PLAIN, 11));
        btnSinkron.addActionListener(e -> manualSync());

        pnlAksi.add(btnToggleKoneksi);
        pnlAksi.add(btnSinkron);

        add(pnlStatus, BorderLayout.WEST);
        add(pnlAksi, BorderLayout.EAST);

        perbaruiTampilan();
    }

    public void perbaruiTampilan() {
        boolean online = server.isOnline();
        int ukuranAntrean = antrean.getUkuranAntrean();

        if (online) {
            lblStatus.setText("[ONLINE] Terhubung ke Server");
            lblStatus.setForeground(new Color(34, 139, 34));
            btnToggleKoneksi.setText("Simulasi Putus Koneksi (Offline)");
            btnToggleKoneksi.setBackground(new Color(255, 235, 235));
        } else {
            lblStatus.setText("[OFFLINE] Mode Antrean Lokal");
            lblStatus.setForeground(new Color(205, 38, 38));
            btnToggleKoneksi.setText("Simulasi Sambung Koneksi (Online)");
            btnToggleKoneksi.setBackground(new Color(235, 255, 235));
        }

        lblAntrean.setText("Antrean: " + ukuranAntrean);
        btnSinkron.setEnabled(online && ukuranAntrean > 0);
    }

    private void toggleKoneksi() {
        boolean newStatus = !server.isOnline();
        server.setOnline(newStatus);
        perbaruiTampilan();
        if (newStatus && antrean.getUkuranAntrean() > 0) {
            int terkirim = syncService.sinkronisasiSekarang();
            perbaruiTampilan();
            JOptionPane.showMessageDialog(this, 
                "Koneksi tersambung. " + terkirim + " transaksi berhasil dikirim ke server.",
                "Sinkronisasi", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void manualSync() {
        int terkirim = syncService.sinkronisasiSekarang();
        perbaruiTampilan();
        JOptionPane.showMessageDialog(this, 
            terkirim + " transaksi berhasil dikirim ke server.",
            "Sinkronisasi", JOptionPane.INFORMATION_MESSAGE);
    }
}
