package com.sinarmart.pos;

import com.sinarmart.pos.gui.MainFrame;

import javax.swing.*;
import java.io.File;

/**
 * Titik Masuk Utama (Main Entry Point) Aplikasi Kasir Toko Sinar Mart.
 */
public class Main {
    public static void main(String[] args) {
        // Terapkan Look and Feel sistem
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        SwingUtilities.invokeLater(() -> {
            String baseDir = System.getProperty("user.dir");
            // Pastikan direktori data ada
            new File(baseDir, "data/struk").mkdirs();

            MainFrame frame = new MainFrame(baseDir);
            frame.setVisible(true);
        });
    }
}
