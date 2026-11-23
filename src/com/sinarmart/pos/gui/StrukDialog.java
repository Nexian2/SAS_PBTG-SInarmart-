package com.sinarmart.pos.gui;

import com.sinarmart.pos.model.Transaksi;
import com.sinarmart.pos.service.Struk;

import javax.swing.*;
import java.awt.*;
import java.io.File;

public class StrukDialog extends JDialog {

    public StrukDialog(Frame parent, Transaksi transaksi, String folderStruk) {
        super(parent, "Struk Transaksi - " + transaksi.getIdTransaksi(), true);
        setLayout(new BorderLayout(10, 10));
        setSize(380, 500);
        setLocationRelativeTo(parent);

        String teksStruk = Struk.generateTeksStruk(transaksi);

        JTextArea txtArea = new JTextArea(teksStruk);
        txtArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        txtArea.setEditable(false);
        txtArea.setMargin(new Insets(15, 20, 15, 20));
        txtArea.setBackground(new Color(255, 255, 250));

        JScrollPane scroll = new JScrollPane(txtArea);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        add(scroll, BorderLayout.CENTER);

        JPanel pnlAksi = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));

        JButton btnSimpanTxt = new JButton("Simpan ke .txt");
        btnSimpanTxt.setBackground(new Color(70, 130, 180));
        btnSimpanTxt.setForeground(Color.WHITE);
        btnSimpanTxt.addActionListener(e -> {
            try {
                File f = Struk.cetakKeFile(transaksi, folderStruk);
                JOptionPane.showMessageDialog(this, 
                    "Struk disimpan: " + f.getName(), 
                    "Sukses", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, 
                    "Gagal menyimpan: " + ex.getMessage(), 
                    "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        JButton btnTutup = new JButton("Tutup");
        btnTutup.addActionListener(e -> dispose());

        pnlAksi.add(btnSimpanTxt);
        pnlAksi.add(btnTutup);
        add(pnlAksi, BorderLayout.SOUTH);
    }
}
