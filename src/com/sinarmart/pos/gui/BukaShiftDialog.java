package com.sinarmart.pos.gui;

import com.sinarmart.pos.model.Shift;

import javax.swing.*;
import java.awt.*;

public class BukaShiftDialog extends JDialog {
    private final JTextField txtNamaKasir;
    private final JTextField txtModalAwal;
    private Shift shiftDibuat;

    public BukaShiftDialog(Frame parent, int nomorUrutShift) {
        super(parent, "Buka Shift Kasir", true);
        setLayout(new BorderLayout(15, 15));
        setSize(400, 240);
        setLocationRelativeTo(parent);
        setResizable(false);

        JPanel pnlForm = new JPanel(new GridLayout(3, 2, 10, 15));
        pnlForm.setBorder(BorderFactory.createEmptyBorder(20, 25, 10, 25));

        pnlForm.add(new JLabel("ID Shift:"));
        JLabel lblIdShift = new JLabel("SHIFT-" + String.format("%03d", nomorUrutShift));
        lblIdShift.setFont(new Font("SansSerif", Font.BOLD, 13));
        pnlForm.add(lblIdShift);

        pnlForm.add(new JLabel("Nama Kasir:"));
        txtNamaKasir = new JTextField("Rina");
        pnlForm.add(txtNamaKasir);

        pnlForm.add(new JLabel("Modal Awal (Rp):"));
        txtModalAwal = new JTextField("200000");
        pnlForm.add(txtModalAwal);

        add(pnlForm, BorderLayout.CENTER);

        JPanel pnlTombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 15));
        JButton btnBatal = new JButton("Batal");
        btnBatal.addActionListener(e -> {
            shiftDibuat = null;
            dispose();
        });

        JButton btnBuka = new JButton("Buka Shift");
        btnBuka.setBackground(new Color(46, 139, 87));
        btnBuka.setForeground(Color.WHITE);
        btnBuka.addActionListener(e -> {
            String nama = txtNamaKasir.getText().trim();
            if (nama.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Nama kasir harus diisi", "Peringatan", JOptionPane.WARNING_MESSAGE);
                return;
            }

            try {
                double modal = Double.parseDouble(txtModalAwal.getText().trim());
                if (modal < 0) {
                    JOptionPane.showMessageDialog(this, "Modal awal tidak boleh negatif", "Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                shiftDibuat = new Shift(lblIdShift.getText(), nama, modal);
                dispose();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Modal awal harus berupa angka", "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        pnlTombol.add(btnBatal);
        pnlTombol.add(btnBuka);
        add(pnlTombol, BorderLayout.SOUTH);
    }

    public Shift getShiftDibuat() {
        return shiftDibuat;
    }
}
