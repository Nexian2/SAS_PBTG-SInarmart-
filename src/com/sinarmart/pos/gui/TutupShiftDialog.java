package com.sinarmart.pos.gui;

import com.sinarmart.pos.model.Shift;
import com.sinarmart.pos.service.Struk;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;

/**
 * Dialog tutup shift: rekapitulasi penjualan, pengeluaran kas laci yang
 * disetujui pemilik, dan rekonsiliasi uang fisik.
 */
public class TutupShiftDialog extends JDialog {
    private final Shift shift;
    private final JTextField txtUangFisik;
    private final JTextField txtPengeluaran;
    private final JTextField txtCatatan;
    private final JCheckBox chkIzinPemilik;
    private final JCheckBox chkPerluKlarifikasi;
    private final JLabel lblSelisih;
    private final JLabel lblSeharusnya;
    private boolean shiftDitutup;

    public TutupShiftDialog(Frame parent, Shift shift) {
        super(parent, "Tutup Shift", true);
        this.shift = shift;
        this.shiftDitutup = false;

        setLayout(new BorderLayout(15, 15));
        setSize(580, 640);
        setLocationRelativeTo(parent);
        setResizable(false);
        getContentPane().setBackground(Tema.BG);

        JPanel pnlJudul = Tema.transparan();
        pnlJudul.setLayout(new BoxLayout(pnlJudul, BoxLayout.Y_AXIS));
        pnlJudul.setBorder(new javax.swing.border.EmptyBorder(20, 24, 2, 24));
        JLabel judul = Tema.judul("Rekonsiliasi Shift", 19f);
        JLabel sub = Tema.lembut(shift.getIdShift() + "  •  " + shift.getNamaKasir()
            + "  •  Shift " + shift.getNomorShift(), 11.5f);
        pnlJudul.add(judul);
        pnlJudul.add(Box.createVerticalStrut(4));
        pnlJudul.add(sub);
        add(pnlJudul, BorderLayout.NORTH);

        JPanel isi = Tema.transparan();
        isi.setLayout(new BoxLayout(isi, BoxLayout.Y_AXIS));
        isi.setBorder(new javax.swing.border.EmptyBorder(8, 24, 0, 24));

        Tema.PanelKartu kartuInfo = Tema.kartu(new GridLayout(6, 2, 8, 10));
        kartuInfo.setBorder(new javax.swing.border.EmptyBorder(14, 16, 14, 16));
        tambahBaris(kartuInfo, "Modal Awal", "Rp " + Struk.formatRupiah(shift.getModalAwal()));
        tambahBaris(kartuInfo, "Penjualan Tunai",
            "Rp " + Struk.formatRupiah(shift.getTotalPenjualanTunai()));
        tambahBaris(kartuInfo, "Penjualan Non-Tunai",
            "Rp " + Struk.formatRupiah(shift.getTotalPenjualanNonTunai()));
        tambahBaris(kartuInfo, "Pengeluaran Kas", "-");
        lblSeharusnya = new JLabel("Rp " + Struk.formatRupiah(shift.getUangSeharusnyaDiLaci()));
        lblSeharusnya.setFont(Tema.font(Font.BOLD, 13f));
        kartuInfo.add(Tema.lembut("Uang Seharusnya di Laci", 11f));
        kartuInfo.add(lblSeharusnya);
        tambahBaris(kartuInfo, "Status Kunci",
            shift.isAktif() ? "Aktif - dikunci setelah tutup" : "Sudah ditutup");
        isi.add(kartuInfo);
        isi.add(Box.createVerticalStrut(12));

        Tema.PanelKartu kartuInput = Tema.kartu(new GridLayout(6, 2, 10, 12));
        kartuInput.setBorder(new javax.swing.border.EmptyBorder(14, 16, 14, 16));

        kartuInput.add(Tema.lembut("Pengeluaran Kas (Rp)", 11f));
        txtPengeluaran = new JTextField("0");
        Tema.gayaField(txtPengeluaran);
        kartuInput.add(txtPengeluaran);

        kartuInput.add(Tema.lembut("Izin Pemilik", 11f));
        chkIzinPemilik = new JCheckBox("Pengeluaran disetujui pemilik");
        chkIzinPemilik.setOpaque(false);
        chkIzinPemilik.setFont(Tema.font(11f));
        kartuInput.add(chkIzinPemilik);

        kartuInput.add(Tema.lembut("Uang Fisik di Laci (Rp)", 11f));
        txtUangFisik = new JTextField();
        Tema.gayaField(txtUangFisik);
        kartuInput.add(txtUangFisik);

        kartuInput.add(Tema.lembut("Selisih", 11f));
        lblSelisih = new JLabel("Rp 0");
        lblSelisih.setFont(Tema.font(Font.BOLD, 14f));
        kartuInput.add(lblSelisih);

        kartuInput.add(Tema.lembut("Catatan Tutup Shift", 11f));
        txtCatatan = new JTextField();
        Tema.gayaField(txtCatatan);
        txtCatatan.setToolTipText("Mis. \"ambil Rp5.000\" bila ada uang diambil dari laci");
        kartuInput.add(txtCatatan);

        kartuInput.add(Tema.lembut("Penanda Klarifikasi", 11f));
        chkPerluKlarifikasi = new JCheckBox("Perlu klarifikasi pemilik");
        chkPerluKlarifikasi.setOpaque(false);
        chkPerluKlarifikasi.setFont(Tema.font(11f));
        chkPerluKlarifikasi.setToolTipText(
            "Ditandai otomatis bila catatan menyebut pengambilan uang tanpa rincian");
        kartuInput.add(chkPerluKlarifikasi);

        txtCatatan.getDocument().addDocumentListener(new DocumentListener() {
            private void periksa() {
                String teks = txtCatatan.getText().toLowerCase();
                boolean mencurigakan = teks.contains("ambil") || teks.contains("diambil")
                    || teks.contains("tanpa") || teks.contains("pinjam");
                if (mencurigakan) {
                    chkPerluKlarifikasi.setSelected(true);
                }
            }
            @Override public void insertUpdate(DocumentEvent e) { periksa(); }
            @Override public void removeUpdate(DocumentEvent e) { periksa(); }
            @Override public void changedUpdate(DocumentEvent e) { periksa(); }
        });

        isi.add(kartuInput);
        add(isi, BorderLayout.CENTER);

        Runnable hitung = () -> {
            try {
                double pengeluaran = angka(txtPengeluaran.getText());
                double fisik = angka(txtUangFisik.getText());
                double seharusnya = shift.getModalAwal() + shift.getTotalPenjualanTunai()
                    - pengeluaran;
                lblSeharusnya.setText("Rp " + Struk.formatRupiah(seharusnya));
                double selisih = fisik - seharusnya;
                if (selisih == 0) {
                    lblSelisih.setText("Rp 0 (Pas)");
                    lblSelisih.setForeground(Tema.HIJAU);
                } else if (selisih > 0) {
                    lblSelisih.setText("+Rp " + Struk.formatRupiah(selisih) + " (Lebih)");
                    lblSelisih.setForeground(Tema.HIJAU);
                } else {
                    lblSelisih.setText("-Rp " + Struk.formatRupiah(Math.abs(selisih)) + " (Kurang)");
                    lblSelisih.setForeground(Tema.MERAH);
                }
            } catch (NumberFormatException ex) {
                lblSelisih.setText("-");
                lblSelisih.setForeground(Tema.TEKS_LEMBUT);
            }
        };
        DocumentListener pendengar = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { hitung.run(); }
            @Override public void removeUpdate(DocumentEvent e) { hitung.run(); }
            @Override public void changedUpdate(DocumentEvent e) { hitung.run(); }
        };
        txtPengeluaran.getDocument().addDocumentListener(pendengar);
        txtUangFisik.getDocument().addDocumentListener(pendengar);

        JPanel pnlTombol = Tema.transparan(new FlowLayout(FlowLayout.RIGHT, 10, 14));
        JButton btnBatal = Tema.tombolGaris("Batal");
        btnBatal.addActionListener(e -> dispose());

        JButton btnTutup = Tema.tombolUtama("Tutup Shift");
        btnTutup.addActionListener(e -> {
            try {
                double pengeluaran = angka(txtPengeluaran.getText());
                double fisik = angka(txtUangFisik.getText());
                if (fisik < 0) {
                    JOptionPane.showMessageDialog(this, "Uang fisik tidak boleh negatif",
                        "Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                if (pengeluaran < 0) {
                    JOptionPane.showMessageDialog(this, "Pengeluaran kas tidak boleh negatif",
                        "Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                if (pengeluaran > 0 && !chkIzinPemilik.isSelected()) {
                    JOptionPane.showMessageDialog(this,
                        "Pengeluaran kas dari laci memerlukan izin Pemilik. "
                        + "Centang persetujuan terlebih dahulu.",
                        "Izin Pemilik Diperlukan", JOptionPane.WARNING_MESSAGE);
                    return;
                }

                String catatan = txtCatatan.getText().trim();
                String catatanKecil = catatan.toLowerCase();
                boolean perluKlarifikasi = chkPerluKlarifikasi.isSelected()
                    || catatanKecil.contains("ambil") || catatanKecil.contains("diambil")
                    || catatanKecil.contains("tanpa") || catatanKecil.contains("pinjam");
                String pesanKonfirmasi = "Tutup shift ini sekarang?"
                    + (catatan.isEmpty() ? "" : "\n\nCatatan: " + catatan)
                    + (perluKlarifikasi ? "\nStatus catatan: PERLU KLARIFIKASI PEMILIK." : "");
                int confirm = JOptionPane.showConfirmDialog(this,
                    pesanKonfirmasi, "Konfirmasi", JOptionPane.YES_NO_OPTION);
                if (confirm == JOptionPane.YES_OPTION) {
                    if (pengeluaran > 0) {
                        shift.catatPengeluaranKas(pengeluaran);
                    }
                    shift.catatCatatanTutup(catatan, perluKlarifikasi);
                    shift.tutupShift(fisik);
                    shiftDitutup = true;
                    dispose();
                }
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Format angka tidak valid",
                    "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        pnlTombol.add(btnBatal);
        pnlTombol.add(btnTutup);
        add(pnlTombol, BorderLayout.SOUTH);
    }

    private void tambahBaris(JPanel panel, String label, String nilai) {
        panel.add(Tema.lembut(label, 11f));
        JLabel l = Tema.teks(nilai, 12.5f);
        l.setFont(Tema.font(Font.BOLD, 12.5f));
        panel.add(l);
    }

    private double angka(String teks) {
        try {
            return Double.parseDouble(teks.trim());
        } catch (NumberFormatException e) {
            throw new NumberFormatException();
        }
    }

    public boolean isShiftDitutup() {
        return shiftDitutup;
    }
}