package com.sinarmart.pos;

import com.sinarmart.pos.gui.LoginDialog;
import com.sinarmart.pos.gui.MainFrame;
import com.sinarmart.pos.model.Pengguna;
import com.sinarmart.pos.service.AuthService;
import com.sinarmart.pos.service.DatabaseLokal;

import javax.swing.*;
import java.io.File;
import java.io.RandomAccessFile;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;

public class Main {
    // Kunci file agar aplikasi tidak bisa dijalankan dua kali sekaligus.
    // Dengan satu instance, aturan shift tidak bisa "diakali" lewat window lain.
    private static FileChannel kunciChannel;

    public static void main(String[] args) {
        String baseDir = System.getProperty("user.dir");
        new File(baseDir, "data").mkdirs();

        if (!ambilKunci(baseDir)) {
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(null,
                "Aplikasi Sinar Mart sudah berjalan.\n"
                + "Tutup jendela aplikasi yang lama terlebih dahulu.",
                "Aplikasi Sudah Berjalan", JOptionPane.WARNING_MESSAGE));
            return;
        }

        SwingUtilities.invokeLater(() -> {
            new File(baseDir, "data/struk").mkdirs();

            try {
                DatabaseLokal.inisialisasi(baseDir);
                AuthService.siapkanAkunBawaan();
            } catch (RuntimeException ex) {
                JOptionPane.showMessageDialog(null,
                    "Gagal menyiapkan database akun.\n"
                    + "Pastikan MySQL (XAMPP/LAMP) sudah berjalan.\n\n"
                    + ex.getMessage(),
                    "Database Tidak Siap", JOptionPane.ERROR_MESSAGE);
                lepasKunci();
                System.exit(1);
                return;
            }

            LoginDialog login = new LoginDialog(null);
            login.setVisible(true);
            Pengguna pengguna = login.getPengguna();
            if (pengguna == null) {
                lepasKunci();
                System.exit(0);
                return;
            }

            MainFrame frame = new MainFrame(baseDir, pengguna);
            frame.setVisible(true);
        });
    }

    private static void lepasKunci() {
        try {
            if (kunciChannel != null) {
                kunciChannel.close();
            }
        } catch (Exception ignored) {
        }
    }

    private static boolean ambilKunci(String baseDir) {
        try {
            File berkasKunci = new File(baseDir, "data/.app.lock");
            kunciChannel = new RandomAccessFile(berkasKunci, "rw").getChannel();
            FileLock lock = kunciChannel.tryLock();
            return lock != null;
        } catch (Exception e) {
            return false;
        }
    }
}
