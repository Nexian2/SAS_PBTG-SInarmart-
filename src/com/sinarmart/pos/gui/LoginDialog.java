package com.sinarmart.pos.gui;

import com.sinarmart.pos.model.Pengguna;
import com.sinarmart.pos.service.AuthService;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;

public class LoginDialog extends JDialog {
    private final JTextField txtUsername;
    private final JPasswordField txtPassword;
    private final JLabel lblError;
    private Pengguna pengguna;

    public LoginDialog(Frame parent) {
        super(parent, "Login - Toko Sinar Mart", true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout(15, 15));
        setSize(520, 300);
        setResizable(false);
        setLocationRelativeTo(parent);

        JPanel pnlJudul = new JPanel(new GridLayout(2, 1));
        pnlJudul.setBorder(BorderFactory.createEmptyBorder(22, 25, 0, 25));

        JLabel lblToko = new JLabel("TOKO SINAR MART");
        lblToko.setFont(lblToko.getFont().deriveFont(Font.BOLD, 20f));
        JLabel lblSub = new JLabel("Sistem Kasir POS - Login Pengguna");
        lblSub.setForeground(Color.GRAY);

        pnlJudul.add(lblToko);
        pnlJudul.add(lblSub);
        add(pnlJudul, BorderLayout.NORTH);

        JPanel pnlForm = new JPanel(new GridLayout(2, 2, 10, 12));
        pnlForm.setBorder(BorderFactory.createEmptyBorder(5, 25, 5, 25));

        pnlForm.add(new JLabel("Username:"));
        txtUsername = new JTextField();
        pnlForm.add(txtUsername);

        pnlForm.add(new JLabel("Password:"));
        txtPassword = new JPasswordField();
        pnlForm.add(txtPassword);

        JPanel pnlTengah = new JPanel(new BorderLayout(0, 8));
        pnlTengah.add(pnlForm, BorderLayout.CENTER);

        lblError = new JLabel(" ");
        lblError.setForeground(new Color(190, 30, 30));
        lblError.setBorder(BorderFactory.createEmptyBorder(0, 25, 0, 25));
        pnlTengah.add(lblError, BorderLayout.SOUTH);

        add(pnlTengah, BorderLayout.CENTER);

        JPanel pnlTombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 15));
        JButton btnBatal = new JButton("Batal");
        btnBatal.addActionListener(e -> dispose());

        JButton btnMasuk = new JButton("Masuk");
        btnMasuk.addActionListener(e -> cobaLogin());

        pnlTombol.add(btnBatal);
        pnlTombol.add(btnMasuk);
        add(pnlTombol, BorderLayout.SOUTH);

        getRootPane().setDefaultButton(btnMasuk);
        getRootPane().registerKeyboardAction(
            e -> dispose(),
            KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
            JComponent.WHEN_IN_FOCUSED_WINDOW);

        SwingUtilities.invokeLater(txtUsername::requestFocusInWindow);
    }

    private void cobaLogin() {
        String username = txtUsername.getText();
        String kataSandi = new String(txtPassword.getPassword());
        Pengguna hasil;
        try {
            hasil = AuthService.login(username, kataSandi);
        } catch (RuntimeException ex) {
            lblError.setText("Gagal terhubung ke database. Cek MySQL lalu coba lagi.");
            return;
        }

        if (hasil == null) {
            lblError.setText("Username atau password salah");
            txtPassword.setText("");
            txtPassword.requestFocusInWindow();
            return;
        }

        this.pengguna = hasil;
        dispose();
    }

    public Pengguna getPengguna() {
        return pengguna;
    }
}