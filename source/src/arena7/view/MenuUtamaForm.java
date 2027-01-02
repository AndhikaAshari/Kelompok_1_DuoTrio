package arena7.view;

import arena7.model.Fitur;
import arena7.model.Pengguna;

import javax.swing.*;
import java.awt.*;

/**
 * Menu utama. Tombol dibuat dari Pengguna.getHakAkses() sehingga tampilan
 * berbeda untuk Admin dan Petugas tanpa percabangan if peran (polimorfisme).
 * Modul tiap fitur dihubungkan satu per satu seiring selesainya pengerjaan.
 */
public class MenuUtamaForm extends JFrame {

    private final Pengguna pengguna;

    public MenuUtamaForm(Pengguna pengguna) {
        super("Arena 7 - Menu Utama");
        this.pengguna = pengguna;
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        JLabel sapa = new JLabel("Selamat datang, " + pengguna.getNamaLengkap()
                + "  |  Peran: " + pengguna.getPeran());
        sapa.setFont(sapa.getFont().deriveFont(Font.BOLD, 14f));
        root.add(sapa, BorderLayout.NORTH);

        JPanel menu = new JPanel(new GridLayout(0, 2, 10, 10));
        for (Fitur f : Fitur.values()) {
            JButton b = new JButton(f.getLabel());
            b.setPreferredSize(new Dimension(230, 54));
            b.setEnabled(pengguna.boleh(f));
            b.addActionListener(e -> bukaModul(f));
            menu.add(b);
        }
        root.add(menu, BorderLayout.CENTER);

        JButton keluar = new JButton("Logout");
        keluar.addActionListener(e -> {
            new LoginForm().setVisible(true);
            dispose();
        });
        JPanel bawah = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bawah.add(keluar);
        root.add(bawah, BorderLayout.SOUTH);

        setContentPane(root);
        pack();
        setLocationRelativeTo(null);
    }

    private void bukaModul(Fitur f) {
        if (f == Fitur.BOOKING) {
            new BookingForm(pengguna).setVisible(true);
        } else if (f == Fitur.PEMBAYARAN) {
            new PembayaranForm(pengguna).setVisible(true);
        } else if (f == Fitur.PEMBATALAN) {
            new PembatalanForm(pengguna).setVisible(true);
        } else if (f == Fitur.LAPORAN) {
            new LaporanForm().setVisible(true);
        } else if (f == Fitur.MASTER_DATA) {
            new DataMasterForm().setVisible(true);
        } else if (f == Fitur.SERVER_WEB) {
            new ServerWebForm().setVisible(true);
        } else {
            JOptionPane.showMessageDialog(this, "Modul \"" + f.getLabel() + "\" belum tersedia.",
                    "Belum tersedia", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    public Pengguna getPengguna() {
        return pengguna;
    }
}
