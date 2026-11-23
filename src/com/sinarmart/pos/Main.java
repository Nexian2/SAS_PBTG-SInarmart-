package com.sinarmart.pos;

import com.sinarmart.pos.gui.MainFrame;

import javax.swing.*;
import java.io.File;

public class Main {
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        SwingUtilities.invokeLater(() -> {
            String baseDir = System.getProperty("user.dir");
            new File(baseDir, "data/struk").mkdirs();

            MainFrame frame = new MainFrame(baseDir);
            frame.setVisible(true);
        });
    }
}
