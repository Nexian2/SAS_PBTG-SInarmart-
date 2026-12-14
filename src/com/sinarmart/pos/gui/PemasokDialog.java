package com.sinarmart.pos.gui;

import com.sinarmart.pos.model.Pemasok;
import com.sinarmart.pos.service.DatabaseLokal;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/**
 * Dialog pengelolaan data pemasok (P2). Menyediakan daftar pemasok tetap
 * beserta status aktifnya untuk pembuatan PO.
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

        setSize(780, 480);
        setLocationRelativeTo(parent);
        setLayout(new BorderLayout(14, 0));
        getContentPane().setBackground(Tema.BG);
        getContentPane().setBackground(Tema.BG);

        JPanel atas = Tema.transparan();
        atas.setLayout(new BoxLayout(atas, BoxLayout.Y_AXIS));
        atas.setBorder(new javax.swing.border.EmptyBorder(16, 18, 6, 18));
        atas.add(Tema.judul("Daftar Pemasok Tetap", 18f));
        atas.add(Box.createVerticalStrut(3));
        atas.add(Tema.lembut("Pemasok aktif dapat dipilih saat membuat pengadaan PO.", 10.5f));
        add(atas, BorderLayout.NORTH);

        Tema.PanelKartu kartuTabel = Tema.kartu(new BorderLayout());
        kartuTabel.setBorder(new javax.swing.border.EmptyBorder(4, 18, 16, 8));
        modelTabel = new DefaultTableModel(new String[]{
            "ID", "Nama Pemasok", "Telepon", "Alamat", "Status"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tabel = new JTable(modelTabel);
        Tema.gayaTabel(tabel);
        tabel.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabel.getColumnModel().getColumn(1).setPreferredWidth(150);
        kartuTabel.add(Tema.gulir(tabel), BorderLayout.CENTER);
        add(kartuTabel, BorderLayout.CENTER);

        Tema.PanelKartu kartuForm = Tema.kartu(new BorderLayout(0, 10));
        kartuForm.setPreferredSize(new Dimension(290, 100));
        kartuForm.setBorder(new javax.swing.border.EmptyBorder(16, 16, 16, 16));
        kartuForm.add(Tema.judul("Form Pemasok", 14f), BorderLayout.NORTH);

        JPanel form = Tema.transparan();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        txtNama = new JTextField();
        Tema.gayaField(txtNama);
        txtTelepon = new JTextField();
        Tema.gayaField(txtTelepon);
        txtAlamat = new JTextField();
        Tema.gayaField(txtAlamat);
        chkAktif = new JCheckBox("Aktif", true);
        chkAktif.setOpaque(false);
        chkAktif.setFont(Tema.font(12f));

        form.add(label("Nama Pemasok"));
        form.add(txtNama);
        form.add(Box.createVerticalStrut(8));
        form.add(label("Telepon"));
        form.add(txtTelepon);
        form.add(Box.createVerticalStrut(8));
        form.add(label("Alamat"));
        form.add(txtAlamat);
        form.add(Box.createVerticalStrut(8));
        form.add(chkAktif);
        kartuForm.add(form, BorderLayout.CENTER);

        JPanel tombol = Tema.transparan(new GridLayout(0, 1, 0, 7));
        JButton btnBaru = Tema.tombolGaris("Pemasok Baru");
        btnBaru.addActionListener(e -> kosongkanForm());
        JButton btnSimpan = Tema.tombolUtama("Simpan");
        btnSimpan.addActionListener(e -> simpan());
        JButton btnTutup = Tema.tombolGaris("Tutup");
        btnTutup.addActionListener(e -> dispose());
        tombol.add(btnBaru);
        tombol.add(btnSimpan);
        tombol.add(btnTutup);
        kartuForm.add(tombol, BorderLayout.SOUTH);

        JPanel wadahForm = Tema.transparan(new BorderLayout());
        wadahForm.setBorder(new javax.swing.border.EmptyBorder(4, 6, 16, 18));
        wadahForm.add(kartuForm, BorderLayout.CENTER);
        add(wadahForm, BorderLayout.EAST);

        tabel.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                isiFormDariBaris();
            }
        });

        perbaruiTabel();
        kosongkanForm();
    }

    private JLabel label(String teks) {
        JLabel l = Tema.lembut(teks, 10.5f);
        l.setFont(Tema.font(Font.BOLD, 10.5f));
        l.setBorder(new javax.swing.border.EmptyBorder(0, 0, 3, 0));
        return l;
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
        int modelRow = tabel.convertRowIndexToModel(row);
        String id = (String) modelTabel.getValueAt(modelRow, 0);
        dipilih = null;
        for (Pemasok p : daftarPemasok) {
            if (p.getIdPemasok().equals(id)) {
                dipilih = p;
                break;
            }
        }
        if (dipilih == null) {
            return;
        }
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
            if (onBerubah != null) {
                onBerubah.run();
            }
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