package com.sinarmart.pos.gui;

import com.sinarmart.pos.model.Shift;

import javax.swing.*;
import java.awt.*;

/**
 * Dialog pembukaan shift. Kasir memilih shift 1 atau 2 dan mengisi modal awal
 * laci. Nama kasir mengikuti akun yang sedang login.
 */
public class BukaShiftDialog extends JDialog {
    private final JTextField txtNamaKasir;
    private final JTextField txtModalAwal;
    private final JComboBox<String> cmbShift;
    private Shift shiftDibuat;

    public BukaShiftDialog(Frame parent, int nomorUrutShift) {
        this(parent, nomorUrutShift, null);
    }

    public BukaShiftDialog(Frame parent, int nomorUrutShift, String namaKasirDefault) {
        super(parent, "Buka Shift Kasir", true);
        setLayout(new BorderLayout(15, 15));
        setSize(460, 370);
        setLocationRelativeTo(parent);
        setResizable(false);
        getContentPane().setBackground(Tema.BG);

        boolean namaTerkunci = namaKasirDefault != null && !namaKasirDefault.trim().isEmpty();

        JPanel pnlJudul = Tema.transparan();
        pnlJudul.setLayout(new BoxLayout(pnlJudul, BoxLayout.Y_AXIS));
        pnlJudul.setBorder(new javax.swing.border.EmptyBorder(22, 24, 4, 24));
        JLabel judul = Tema.judul("Buka Shift Kasir", 20f);
        JLabel sub = Tema.lembut("Catat modal awal laci sebelum melayani transaksi.", 11.5f);
        pnlJudul.add(judul);
        pnlJudul.add(Box.createVerticalStrut(4));
        pnlJudul.add(sub);
        add(pnlJudul, BorderLayout.NORTH);

        Tema.PanelKartu kartu = Tema.kartu(new GridLayout(4, 2, 10, 14));
        kartu.setBorder(new javax.swing.border.EmptyBorder(20, 24, 20, 24));

        kartu.add(Tema.lembut("ID Shift", 12f));
        kartu.add(Tema.teks("SHIFT-" + String.format("%03d", nomorUrutShift), 13f));

        kartu.add(Tema.lembut("Shift", 12f));
        cmbShift = new JComboBox<>(new String[]{"Shift 1", "Shift 2"});
        Tema.gayaCombo(cmbShift);
        kartu.add(cmbShift);

        kartu.add(Tema.lembut("Nama Kasir", 12f));
        txtNamaKasir = new JTextField(namaTerkunci ? namaKasirDefault.trim() : "Rina");
        Tema.gayaField(txtNamaKasir);
        if (namaTerkunci) {
            txtNamaKasir.setEditable(false);
            txtNamaKasir.setToolTipText("Nama mengikuti akun yang login");
        }
        kartu.add(txtNamaKasir);

        kartu.add(Tema.lembut("Modal Awal (Rp)", 12f));
        txtModalAwal = new JTextField("200000");
        Tema.gayaField(txtModalAwal);
        kartu.add(txtModalAwal);

        JPanel wadahKartu = Tema.transparan(new BorderLayout());
        wadahKartu.setBorder(new javax.swing.border.EmptyBorder(0, 24, 0, 24));
        wadahKartu.add(kartu, BorderLayout.CENTER);
        add(wadahKartu, BorderLayout.CENTER);

        JPanel pnlTombol = Tema.transparan(new FlowLayout(FlowLayout.RIGHT, 10, 14));
        JButton btnBatal = Tema.tombolGaris("Batal");
        btnBatal.addActionListener(e -> {
            shiftDibuat = null;
            dispose();
        });

        JButton btnBuka = Tema.tombolUtama("Buka Shift");
        btnBuka.addActionListener(e -> {
            String nama = txtNamaKasir.getText().trim();
            if (nama.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Nama kasir harus diisi",
                    "Peringatan", JOptionPane.WARNING_MESSAGE);
                return;
            }

            try {
                double modal = Double.parseDouble(txtModalAwal.getText().trim());
                if (modal < 0) {
                    JOptionPane.showMessageDialog(this, "Modal awal tidak boleh negatif",
                        "Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                shiftDibuat = new Shift("SHIFT-" + String.format("%03d", nomorUrutShift),
                    nama, modal);
                shiftDibuat.setNomorShift(cmbShift.getSelectedIndex() + 1);
                dispose();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Modal awal harus berupa angka",
                    "Error", JOptionPane.ERROR_MESSAGE);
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