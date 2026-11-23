package com.sinarmart.pos.gui;

import com.sinarmart.pos.model.Shift;
import com.sinarmart.pos.service.Struk;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;

/**
 * Dialog Rekap dan Tutup Shift Kasir.
 * Menghitung selisih uang fisik laci kasir terhadap uang yang seharusnya ada.
 */
public class TutupShiftDialog extends JDialog {
    private final Shift shift;
    private final JTextField txtUangFisik;
    private final JLabel lblSelisih;
    private boolean shiftDitutup;

    public TutupShiftDialog(Frame parent, Shift shift) {
        super(parent, "Tutup Shift & Rekap Kasir - Toko Sinar Mart", true);
        this.shift = shift;
        this.shiftDitutup = false;

        setLayout(new BorderLayout(15, 15));
        setSize(480, 420);
        setLocationRelativeTo(parent);
        setResizable(false);

        JPanel pnlContent = new JPanel();
        pnlContent.setLayout(new BoxLayout(pnlContent, BoxLayout.Y_AXIS));
        pnlContent.setBorder(BorderFactory.createEmptyBorder(20, 25, 10, 25));

        JLabel title = new JLabel("Rekapitulasi Shift: " + shift.getIdShift() + " (" + shift.getNamaKasir() + ")");
        title.setFont(new Font("SansSerif", Font.BOLD, 14));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlContent.add(title);
        pnlContent.add(Box.createVerticalStrut(15));

        JPanel pnlInfo = new JPanel(new GridLayout(4, 2, 8, 8));
        pnlInfo.setAlignmentX(Component.LEFT_ALIGNMENT);

        pnlInfo.add(new JLabel("Modal Awal Laci:"));
        pnlInfo.add(new JLabel("Rp " + Struk.formatRupiah(shift.getModalAwal())));

        pnlInfo.add(new JLabel("Total Penjualan Tunai:"));
        pnlInfo.add(new JLabel("Rp " + Struk.formatRupiah(shift.getTotalPenjualanTunai())));

        pnlInfo.add(new JLabel("Total Penjualan Non-Tunai:"));
        pnlInfo.add(new JLabel("Rp " + Struk.formatRupiah(shift.getTotalPenjualanNonTunai())));

        pnlInfo.add(new JLabel("Uang Seharusnya di Laci:"));
        JLabel lblSeharusnya = new JLabel("Rp " + Struk.formatRupiah(shift.getUangSeharusnyaDiLaci()));
        lblSeharusnya.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblSeharusnya.setForeground(new Color(0, 102, 204));
        pnlInfo.add(lblSeharusnya);

        pnlContent.add(pnlInfo);
        pnlContent.add(Box.createVerticalStrut(15));
        pnlContent.add(new JSeparator());
        pnlContent.add(Box.createVerticalStrut(15));

        JPanel pnlFisik = new JPanel(new GridLayout(2, 2, 8, 10));
        pnlFisik.setAlignmentX(Component.LEFT_ALIGNMENT);

        pnlFisik.add(new JLabel("Uang Fisik Dihitung (Rp):"));
        txtUangFisik = new JTextField();
        txtUangFisik.setFont(new Font("SansSerif", Font.BOLD, 13));
        pnlFisik.add(txtUangFisik);

        pnlFisik.add(new JLabel("Status / Selisih:"));
        lblSelisih = new JLabel("Rp 0 (Sesuai)");
        lblSelisih.setFont(new Font("SansSerif", Font.BOLD, 13));
        pnlFisik.add(lblSelisih);

        pnlContent.add(pnlFisik);

        add(pnlContent, BorderLayout.CENTER);

        // Listener hitung selisih real-time
        txtUangFisik.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { hitung(); }
            @Override public void removeUpdate(DocumentEvent e) { hitung(); }
            @Override public void changedUpdate(DocumentEvent e) { hitung(); }

            private void hitung() {
                try {
                    double fisik = Double.parseDouble(txtUangFisik.getText().trim());
                    double selisih = fisik - shift.getUangSeharusnyaDiLaci();
                    if (selisih == 0) {
                        lblSelisih.setText("Rp 0 (Sesuai/Balance)");
                        lblSelisih.setForeground(new Color(34, 139, 34));
                    } else if (selisih > 0) {
                        lblSelisih.setText("+Rp " + Struk.formatRupiah(selisih) + " (Surplus/Lebih)");
                        lblSelisih.setForeground(new Color(0, 102, 204));
                    } else {
                        lblSelisih.setText("-Rp " + Struk.formatRupiah(Math.abs(selisih)) + " (Defisit/Kurang)");
                        lblSelisih.setForeground(new Color(205, 38, 38));
                    }
                } catch (NumberFormatException ex) {
                    lblSelisih.setText("-");
                    lblSelisih.setForeground(Color.BLACK);
                }
            }
        });

        JPanel pnlTombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 15));
        JButton btnBatal = new JButton("Batal");
        btnBatal.addActionListener(e -> dispose());

        JButton btnTutup = new JButton("Tutup & Kunci Shift");
        btnTutup.setBackground(new Color(205, 38, 38));
        btnTutup.setForeground(Color.WHITE);
        btnTutup.setFont(new Font("SansSerif", Font.BOLD, 12));
        btnTutup.addActionListener(e -> {
            try {
                double fisik = Double.parseDouble(txtUangFisik.getText().trim());
                if (fisik < 0) {
                    JOptionPane.showMessageDialog(this, "Nominal uang fisik tidak boleh negatif!", "Kesalahan", JOptionPane.ERROR_MESSAGE);
                    return;
                }

                int confirm = JOptionPane.showConfirmDialog(this, 
                    "Apakah Anda yakin ingin menutup dan mengunci shift ini?\nSetelah ditutup, transaksi baru tidak dapat dicatat pada shift ini.",
                    "Konfirmasi Tutup Shift", JOptionPane.YES_NO_OPTION);

                if (confirm == JOptionPane.YES_OPTION) {
                    shift.tutupShift(fisik);
                    shiftDitutup = true;
                    dispose();
                }
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Masukkan angka nominal uang fisik yang valid!", "Kesalahan", JOptionPane.ERROR_MESSAGE);
            }
        });

        pnlTombol.add(btnBatal);
        pnlTombol.add(btnTutup);
        add(pnlTombol, BorderLayout.SOUTH);
    }

    public boolean isShiftDitutup() {
        return shiftDitutup;
    }
}
