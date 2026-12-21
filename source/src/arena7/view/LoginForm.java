package arena7.view;

import arena7.dao.DAOException;
import arena7.dao.impl.PenggunaDAOImpl;
import arena7.model.Pengguna;
import arena7.service.AuthService;
import arena7.service.AutentikasiException;
import arena7.service.ValidasiException;

import javax.swing.*;
import java.awt.*;
import java.util.concurrent.ExecutionException;

/** Form login (F1). Akses basis data dijalankan di SwingWorker; tampilan diperbarui di EDT. */
public class LoginForm extends JFrame {

    private final AuthService authService = new AuthService(new PenggunaDAOImpl());

    private final JTextField txtUsername = new JTextField(18);
    private final JPasswordField txtSandi = new JPasswordField(18);
    private final JButton btnMasuk = new JButton("Masuk");
    private final JButton btnKeluar = new JButton("Keluar");
    private final JLabel lblPesan = new JLabel(" ");

    public LoginForm() {
        super("Arena 7 - Login");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        susunTampilan();
        pasangEvent();
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
    }

    private void susunTampilan() {
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBorder(BorderFactory.createEmptyBorder(20, 28, 20, 28));

        JLabel judul = new JLabel("Arena 7", SwingConstants.CENTER);
        judul.setFont(judul.getFont().deriveFont(Font.BOLD, 24f));
        JLabel sub = new JLabel("Sistem Penyewaan Lapangan Futsal", SwingConstants.CENTER);
        JPanel atas = new JPanel(new GridLayout(2, 1));
        atas.add(judul);
        atas.add(sub);
        root.add(atas, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, 4, 5, 4);
        g.anchor = GridBagConstraints.WEST;
        g.gridx = 0; g.gridy = 0; form.add(new JLabel("Username"), g);
        g.gridx = 1; form.add(txtUsername, g);
        g.gridx = 0; g.gridy = 1; form.add(new JLabel("Kata sandi"), g);
        g.gridx = 1; form.add(txtSandi, g);
        lblPesan.setForeground(new Color(0xB00020));
        g.gridx = 0; g.gridy = 2; g.gridwidth = 2; form.add(lblPesan, g);
        root.add(form, BorderLayout.CENTER);

        JPanel tombol = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        tombol.add(btnMasuk);
        tombol.add(btnKeluar);
        root.add(tombol, BorderLayout.SOUTH);

        setContentPane(root);
        getRootPane().setDefaultButton(btnMasuk);
    }

    private void pasangEvent() {
        btnMasuk.addActionListener(e -> prosesLogin());
        btnKeluar.addActionListener(e -> dispose());
    }

    private void prosesLogin() {
        // Baca field di EDT sebelum worker berjalan
        final String username = txtUsername.getText();
        final String sandi = new String(txtSandi.getPassword());

        btnMasuk.setEnabled(false);
        tampilkanPesan("Memeriksa...", Color.DARK_GRAY);

        new SwingWorker<Pengguna, Void>() {
            @Override
            protected Pengguna doInBackground() throws Exception {
                return authService.login(username, sandi);   // thread latar belakang
            }

            @Override
            protected void done() {                          // kembali ke EDT
                btnMasuk.setEnabled(true);
                try {
                    Pengguna p = get();
                    new MenuUtamaForm(p).setVisible(true);
                    dispose();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    tampilkanKesalahan(ex.getCause());
                }
            }
        }.execute();
    }

    private void tampilkanKesalahan(Throwable sebab) {
        txtSandi.setText("");
        if (sebab instanceof ValidasiException || sebab instanceof AutentikasiException) {
            tampilkanPesan(sebab.getMessage(), new Color(0xB00020));
        } else if (sebab instanceof DAOException) {
            tampilkanPesan("Koneksi basis data gagal. Periksa Laragon dan db.properties.", new Color(0xB00020));
            JOptionPane.showMessageDialog(this, sebab.getMessage(), "Kesalahan Basis Data",
                    JOptionPane.ERROR_MESSAGE);
        } else {
            tampilkanPesan("Terjadi kesalahan tak terduga.", new Color(0xB00020));
        }
    }

    private void tampilkanPesan(String teks, Color warna) {
        lblPesan.setForeground(warna);
        lblPesan.setText(teks);
        pack();
    }
}
