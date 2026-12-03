package com.sinarmart.pos.gui;

import com.sinarmart.pos.model.Pemasok;
import com.sinarmart.pos.service.DatabaseLokal;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/**
 * Dialog pengelolaan data pemasok (P2).
 */
public class PemasokDialog extends JDialog {
    private final List<Pemasok> daftarPemasok;
    private final Runnable onBerubah;
    private final DefaultTableModel modelTabel;
    private final JTable tabel;
    private final JTextField txtNama;
    private final JTextField txtTelepon;
    private final JTextField txtAlamat;
    private final JCheckBox chkAktif;
    private Pemasok dipilih;

    public PemasokDialog(Frame parent, List<Pemasok> daftarPemasok, Runnable onBerubah) {
        super(parent, "Kelola Pemasok", true);
        this.daftarPemasok = daftarPemasok;
        this.onBerubah = onBerubah;

        setSize(720, 440);
        setLocationRelativeTo(parent);
        setLayout(new BorderLayout(10, 10));

        modelTabel = new DefaultTableModel(new String[]{
            "ID", "Nama Pemasok", "Telepon", "Alamat", "Status"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tabel = new JTable(modelTabel);
        tabel.setRowHeight(24);
        tabel.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JPanel pnlTabel = new JPanel(new BorderLayout(5, 5));
        pnlTabel.setBorder(BorderFactory.createTitledBorder("Daftar Pemasok"));
        pnlTabel.add(new JScrollPane(tabel), BorderLayout.CENTER);
        add(pnlTabel, BorderLayout.CENTER);

        JPanel pnlForm = new JPanel(new BorderLayout(8, 8));
        pnlForm.setBorder(BorderFactory.createTitledBorder("Form Pemasok"));
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        txtNama = new JTextField();
        txtTelepon = new JTextField();
        txtAlamat = new JTextField();
        chkAktif = new JCheckBox("Aktif", true);
        form.add(new JLabel("Nama:"));
        form.add(txtNama);
        form.add(new JLabel("Telepon:"));
        form.add(txtTelepon);
        form.add(new JLabel("Alamat:"));
        form.add(txtAlamat);
        form.add(new JLabel("Status:"));
        form.add(chkAktif);
        pnlForm.add(form, BorderLayout.NORTH);

        JPanel pnlTombol = new JPanel(new GridLayout(0, 1, 6, 6));
        JButton btnBaru = new JButton("Pemasok Baru");
        btnBaru.addActionListener(e -> kosongkanForm());
        JButton btnSimpan = new JButton("Simpan");
        btnSimpan.addActionListener(e -> simpan());
        JButton btnTutup = new JButton("Tutup");
        btnTutup.addActionListener(e -> dispose());

        pnlTombol.add(btnBaru);
        pnlTombol.add(btnSimpan);
        pnlTombol.add(btnTutup);
        pnlForm.add(pnlTombol, BorderLayout.CENTER);
        add(pnlForm, BorderLayout.EAST);

        tabel.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                isiFormDariBaris();
            }
        });

        perbaruiTabel();
        kosongkanForm();
    }

    private void perbaruiTabel() {
        modelTabel.setRowCount(0);
        for (Pemasok p : daftarPemasok) {
            modelTabel.addRow(new Object[]{
                p.getIdPemasok(), p.getNama(), p.getTelepon(), p.getAlamat(),
                p.isAktif() ? "Aktif" : "Nonaktif"
            });
        }
    }

    private void isiFormDariBaris() {
        int row = tabel.getSelectedRow();
        if (row == -1) {
            return;
        }
        String id = (String) modelTabel.getValueAt(row, 0);
        dipilih = null;
        for (Pemasok p : daftarPemasok) {
            if (p.getIdPemasok().equals(id)) {
                dipilih = p;
                break;
            }
        }
        if (dipilih == null) return;
        txtNama.setText(dipilih.getNama());
        txtTelepon.setText(dipilih.getTelepon());
        txtAlamat.setText(dipilih.getAlamat());
        chkAktif.setSelected(dipilih.isAktif());
    }

    private void kosongkanForm() {
        dipilih = null;
        tabel.clearSelection();
        txtNama.setText("");
        txtTelepon.setText("");
        txtAlamat.setText("");
        chkAktif.setSelected(true);
    }

    private void simpan() {
        try {
            String nama = txtNama.getText().trim();
            if (nama.isEmpty()) {
                throw new IllegalArgumentException("Nama pemasok wajib diisi");
            }
            if (dipilih == null) {
                Pemasok baru = new Pemasok(idBerikutnya(), nama,
                    txtTelepon.getText().trim(), txtAlamat.getText().trim());
                baru.setAktif(chkAktif.isSelected());
                daftarPemasok.add(baru);
            } else {
                dipilih.setNama(nama);
                dipilih.setTelepon(txtTelepon.getText().trim());
                dipilih.setAlamat(txtAlamat.getText().trim());
                dipilih.setAktif(chkAktif.isSelected());
            }
            DatabaseLokal.simpanPemasok(daftarPemasok);
            perbaruiTabel();
            if (onBerubah != null) onBerubah.run();
            JOptionPane.showMessageDialog(this, "Data pemasok berhasil disimpan",
                "Berhasil", JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                "Data Pemasok Ditolak", JOptionPane.ERROR_MESSAGE);
        }
    }

    private String idBerikutnya() {
        int nomor = 1;
        for (Pemasok p : daftarPemasok) {
            String id = p.getIdPemasok();
            if (id != null && id.startsWith("PMK-")) {
                try {
                    nomor = Math.max(nomor, Integer.parseInt(id.substring(4)) + 1);
                } catch (NumberFormatException ignored) {}
            }
        }
        return String.format("PMK-%03d", nomor);
    }
}