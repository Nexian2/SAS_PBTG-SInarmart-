package com.sinarmart.pos.gui;

import com.sinarmart.pos.model.Transaksi;
import com.sinarmart.pos.service.Struk;

import javax.swing.*;
import java.awt.*;
import java.awt.print.PrinterException;
import java.io.File;

/**
 * Menampilkan struk transaksi, menyimpan salinan .txt, dan mencetak struk
 * melalui dialog printer sistem.
 */
public class StrukDialog extends JDialog {

    public StrukDialog(Frame parent, Transaksi transaksi, String folderStruk) {
        super(parent, "Struk Transaksi - " + transaksi.getIdTransaksi(), true);
        setLayout(new BorderLayout(0, 10));
        setSize(430, 610);
        setLocationRelativeTo(parent);
        getContentPane().setBackground(Tema.BG);

        JPanel atas = Tema.transparan();
        atas.setLayout(new BoxLayout(atas, BoxLayout.Y_AXIS));
        atas.setBorder(new javax.swing.border.EmptyBorder(16, 18, 6, 18));
        atas.add(Tema.judul("Struk Transaksi", 18f));
        atas.add(Box.createVerticalStrut(3));
        atas.add(Tema.lembut(transaksi.getIdTransaksi()
            + "  •  " + transaksi.getNamaKasir(), 10.5f));
        add(atas, BorderLayout.NORTH);

        String teksStruk = Struk.generateTeksStruk(transaksi);

        JTextArea txtArea = new JTextArea(teksStruk);
        txtArea.setEditable(false);
        txtArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        txtArea.setMargin(new Insets(16, 18, 16, 18));
        txtArea.setBackground(Color.WHITE);

        Tema.PanelKartu kartu = Tema.kartu(new BorderLayout());
        kartu.setBorder(new javax.swing.border.EmptyBorder(4, 18, 4, 18));
        JScrollPane scroll = new JScrollPane(txtArea);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        kartu.add(scroll, BorderLayout.CENTER);
        add(kartu, BorderLayout.CENTER);

        JPanel pnlAksi = Tema.transparan(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        pnlAksi.setBorder(new javax.swing.border.EmptyBorder(0, 10, 4, 10));

        JButton btnSimpanTxt = Tema.tombolGaris("Simpan .txt");
        btnSimpanTxt.addActionListener(e -> {
            try {
                File f = Struk.cetakKeFile(transaksi, folderStruk);
                JOptionPane.showMessageDialog(this,
                    "Struk disimpan: " + f.getName(),
                    "Struk Tersimpan", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this,
                    "Gagal menyimpan: " + ex.getMessage(),
                    "Gagal Menyimpan", JOptionPane.ERROR_MESSAGE);
            }
        });

        JButton btnCetak = Tema.tombolLembut("Cetak");
        btnCetak.addActionListener(e -> {
            JTextArea cetak = new JTextArea(teksStruk);
            cetak.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 10));
            cetak.setSize(320, 560);
            try {
                boolean sukses = cetak.print(null, null, true, null, null, true);
                if (sukses) {
                    JOptionPane.showMessageDialog(this, "Struk dikirim ke printer",
                        "Cetak Struk", JOptionPane.INFORMATION_MESSAGE);
                }
            } catch (PrinterException ex) {
                JOptionPane.showMessageDialog(this,
                    "Gagal mencetak: " + ex.getMessage(),
                    "Cetak Gagal", JOptionPane.ERROR_MESSAGE);
            }
        });

        JButton btnTutup = Tema.tombolUtama("Tutup");
        btnTutup.addActionListener(e -> dispose());
        pnlAksi.add(btnSimpanTxt);
        pnlAksi.add(btnCetak);
        pnlAksi.add(btnTutup);
        add(pnlAksi, BorderLayout.SOUTH);
    }
}