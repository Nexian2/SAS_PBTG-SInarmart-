package com.sinarmart.pos.gui;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.table.JTableHeader;
import java.awt.*;

/**
 * Penyesuai tampilan bawaan Swing. Aplikasi sengaja memakai gaya default
 * (tanpa tema warna, sudut membulat, atau bayangan) agar tampil sederhana
 * dan konsisten dengan lingkungan desktop biasa.
 */
public final class Tema {
    private static final Color WARNA_DASAR = new Color(238, 238, 238);

    public static final Color NAVY = Color.BLACK;
    public static final Color NAVY_LEBIH = Color.BLACK;
    public static final Color NAVY_MUDA = Color.BLACK;
    public static final Color BIRU = Color.BLACK;
    public static final Color BIRU_MUDA = WARNA_DASAR;
    public static final Color KUNING = Color.BLACK;
    public static final Color KUNING_MUDA = WARNA_DASAR;
    public static final Color HIJAU = Color.BLACK;
    public static final Color HIJAU_MUDA = WARNA_DASAR;
    public static final Color MERAH = Color.BLACK;
    public static final Color MERAH_MUDA = WARNA_DASAR;
    public static final Color UNGU = Color.BLACK;
    public static final Color BG = WARNA_DASAR;
    public static final Color KARTU = WARNA_DASAR;
    public static final Color TEKS = Color.BLACK;
    public static final Color TEKS_LEMBUT = Color.BLACK;
    public static final Color TEKS_SANGAT_LEMBUT = Color.DARK_GRAY;
    public static final Color GARIS = Color.GRAY;
    public static final Color BARIS_SELANG = Color.WHITE;

    private Tema() {
    }

    public static Font font(int gaya, float ukuran) {
        Font dasar = UIManager.getFont("Label.font");
        if (dasar == null) {
            dasar = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
        }
        return dasar.deriveFont(gaya, ukuran);
    }

    public static Font font(float ukuran) {
        return font(Font.PLAIN, ukuran);
    }

    /** Tidak ada tema khusus; seluruh komponen memakai Look and Feel bawaan. */
    public static void pasang() {
    }

    public static JPanel transparan(LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setOpaque(false);
        return p;
    }

    public static JPanel transparan() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        return p;
    }

    public static JPanel panel(Color warna, LayoutManager layout) {
        JPanel p = new JPanel(layout);
        return p;
    }

    public static PanelKartu kartu(LayoutManager layout) {
        PanelKartu p = new PanelKartu();
        p.setLayout(layout);
        return p;
    }

    public static PanelKartu kartu() {
        return kartu(new BorderLayout());
    }

    public static JLabel judul(String teks, float ukuran) {
        JLabel l = new JLabel(teks);
        l.setFont(font(Font.BOLD, ukuran));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    public static JLabel teks(String teks, float ukuran) {
        JLabel l = new JLabel(teks);
        l.setFont(font(ukuran));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    public static JLabel lembut(String teks, float ukuran) {
        JLabel l = new JLabel(teks);
        l.setFont(font(ukuran));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    public static JLabel lencana(String teks, Color latar, Color teksWarna) {
        JLabel l = new JLabel(teks);
        l.setFont(font(Font.BOLD, 10.5f));
        l.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Color.GRAY),
            BorderFactory.createEmptyBorder(3, 8, 3, 8)));
        return l;
    }

    public static JButton tombol(String teks, Color latar, Color warnaTeks) {
        return new JButton(teks);
    }

    public static JButton tombolUtama(String teks) {
        return new JButton(teks);
    }

    public static JButton tombolLembut(String teks) {
        return new JButton(teks);
    }

    public static JButton tombolGaris(String teks) {
        return new JButton(teks);
    }

    public static void gayaTabel(JTable tabel) {
        tabel.setFillsViewportHeight(true);
    }

    public static JScrollPane gulir(JTable tabel) {
        return new JScrollPane(tabel);
    }

    public static JScrollPane gulir(Component komponen) {
        return new JScrollPane(komponen);
    }

    public static void gayaField(JTextField field) {
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        int tinggi = field.getPreferredSize().height;
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE,
            tinggi > 0 ? tinggi : 24));
    }

    public static void gayaCombo(JComboBox<?> combo) {
        combo.setAlignmentX(Component.LEFT_ALIGNMENT);
        int tinggi = combo.getPreferredSize().height;
        combo.setMaximumSize(new Dimension(Integer.MAX_VALUE,
            tinggi > 0 ? tinggi : 24));
    }

    public static Border padding(int atas, int kiri, int bawah, int kanan) {
        return BorderFactory.createEmptyBorder(atas, kiri, bawah, kanan);
    }

    public static PanelKartu kartuBerjudul(String judul) {
        PanelKartu k = kartu(new BorderLayout());
        k.add(judul(judul, 14f), BorderLayout.NORTH);
        return k;
    }

    /** Panel biasa tanpa dekorasi tambahan. */
    public static class PanelKartu extends JPanel {
        public PanelKartu() {
            super();
        }

        public PanelKartu(int radius) {
            super();
        }

        public void setWarnaKartu(Color warna) {
        }
    }

    /** Tombol biasa; dipertahankan agar panel lama tetap kompatibel. */
    public static class TombolBulat extends JButton {
        public TombolBulat(String teks, Color latar, Color teksWarna) {
            super(teks);
        }
    }
}