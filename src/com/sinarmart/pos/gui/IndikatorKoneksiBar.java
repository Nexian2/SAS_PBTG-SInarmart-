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

    private final JLabel lblAntrean;
    private final JButton btnToggleKoneksi;
    private final JButton btnSinkron;

    public IndikatorKoneksiBar(LayananServer server, AntreanKirim antrean, SinkronisasiService syncService) {
        this.server = server;
        this.antrean = antrean;
        this.syncService = syncService;

        setLayout(new BorderLayout(10, 0));
        setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, Color.GRAY),
            BorderFactory.createEmptyBorder(6, 12, 6, 12)
        ));

        JPanel pnlStatus = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        lblAntrean = new JLabel();
        pnlStatus.add(lblAntrean);

        JPanel pnlAksi = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));

        btnToggleKoneksi = new JButton();
        btnToggleKoneksi.addActionListener(e -> toggleKoneksi());

        btnSinkron = new JButton("Sinkronkan Antrean");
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

        btnToggleKoneksi.setText("Ganti Mode (" + (online ? "Online" : "Offline") + ")");
        lblAntrean.setText("Antrean: " + ukuranAntrean);
        btnSinkron.setEnabled(online && ukuranAntrean > 0);
    }

    private void toggleKoneksi() {
        boolean newStatus = !server.isOnline();
        server.setOnline(newStatus);
        perbaruiTampilan();

        if (newStatus) {
            int sisa = antrean.getUkuranAntrean();
            if (sisa > 0) {
                int terkirim = syncService.sinkronisasiSekarang();
                perbaruiTampilan();
                JOptionPane.showMessageDialog(this,
                    "Mode: Online\n" + terkirim + " transaksi dikirim ke server",
                    "Status Koneksi", JOptionPane.INFORMATION_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(this,
                    "Mode: Online\nTerhubung ke server",
                    "Status Koneksi", JOptionPane.INFORMATION_MESSAGE);
            }
        } else {
            JOptionPane.showMessageDialog(this,
                "Mode: Offline\nTransaksi akan disimpan ke antrean lokal",
                "Status Koneksi", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void manualSync() {
        int terkirim = syncService.sinkronisasiSekarang();
        perbaruiTampilan();
        JOptionPane.showMessageDialog(this,
            terkirim + " transaksi berhasil dikirim ke server",
            "Sinkronisasi", JOptionPane.INFORMATION_MESSAGE);
    }
}
