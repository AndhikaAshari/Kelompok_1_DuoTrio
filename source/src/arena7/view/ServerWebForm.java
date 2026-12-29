package arena7.view;

import arena7.web.WebServer;

import javax.swing.*;
import java.awt.*;
import java.net.BindException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Collections;

/**
 * Menyalakan dan mematikan website pelanggan dari aplikasi Swing (khusus Admin). Server dibagi oleh semua
 * jendela ini, sehingga membuka form lagi menampilkan keadaan yang sebenarnya.
 */
public class ServerWebForm extends JFrame {

    private static final WebServer SERVER = new WebServer();

    private final JTextField txtPort = new JTextField("8080", 6);
    private final JButton btnMulai = new JButton("Mulai Server");
    private final JButton btnHenti = new JButton("Hentikan Server");
    private final JLabel lblStatus = new JLabel(" ");
    private final JTextArea areaAlamat = new JTextArea(9, 46);

    public ServerWebForm() {
        super("Arena 7 - Server Web Pelanggan");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        JLabel info = new JLabel("<html>Website ini dipakai pelanggan untuk melihat jadwal dan memesan lapangan "
                + "lewat HP.<br>HP dan komputer ini harus berada pada jaringan Wi-Fi yang sama.</html>");
        root.add(info, BorderLayout.NORTH);

        JPanel tengah = new JPanel(new BorderLayout(0, 8));
        JPanel baris = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        baris.add(new JLabel("Port"));
        baris.add(txtPort);
        baris.add(btnMulai);
        baris.add(btnHenti);
        tengah.add(baris, BorderLayout.NORTH);
        lblStatus.setFont(lblStatus.getFont().deriveFont(Font.BOLD));
        tengah.add(lblStatus, BorderLayout.CENTER);
        areaAlamat.setEditable(false);
        areaAlamat.setLineWrap(true);
        areaAlamat.setWrapStyleWord(true);
        tengah.add(new JScrollPane(areaAlamat), BorderLayout.SOUTH);
        root.add(tengah, BorderLayout.CENTER);

        btnMulai.addActionListener(e -> mulai());
        btnHenti.addActionListener(e -> henti());
        setContentPane(root);
        pack();
        setLocationRelativeTo(null);
        segarkan();
    }

    private void mulai() {
        final int port;
        try {
            port = Integer.parseInt(txtPort.getText().trim());
            if (port < 1024 || port > 65535) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Port harus angka 1024 sampai 65535, misalnya 8080.",
                    "Periksa Masukan", JOptionPane.WARNING_MESSAGE);
            return;
        }
        btnMulai.setEnabled(false);
        TugasLatar.jalankan(() -> SERVER.mulai(port), p -> segarkan(), sebab -> {
            segarkan();
            if (sebab instanceof BindException) {
                JOptionPane.showMessageDialog(this, "Port " + port + " sedang dipakai program lain. Ganti nomor port.",
                        "Server Gagal Dimulai", JOptionPane.ERROR_MESSAGE);
            } else if (sebab instanceof IllegalStateException) {
                JOptionPane.showMessageDialog(this, sebab.getMessage(), "Server", JOptionPane.INFORMATION_MESSAGE);
            } else {
                TugasLatar.tampilkanKesalahan(this, sebab);
            }
        });
    }

    private void henti() {
        SERVER.berhenti();
        segarkan();
    }

    private void segarkan() {
        boolean jalan = SERVER.berjalan();
        btnMulai.setEnabled(!jalan);
        btnHenti.setEnabled(jalan);
        txtPort.setEnabled(!jalan);
        if (!jalan) {
            lblStatus.setForeground(Color.DARK_GRAY);
            lblStatus.setText("Status: server berhenti");
            areaAlamat.setText("Tekan Mulai Server, lalu buka alamat yang tampil di sini dari browser HP.");
            return;
        }
        int port = SERVER.getPort();
        lblStatus.setForeground(new Color(0x1B5E20));
        lblStatus.setText("Status: server berjalan pada port " + port);
        StringBuilder sb = new StringBuilder("Buka salah satu alamat ini di browser HP:\n");
        for (String ip : alamatLokal()) {
            sb.append("  http://").append(ip).append(':').append(port).append("/\n");
        }
        sb.append("\nDi komputer ini: http://localhost:").append(port).append("/\n")
          .append("\nJika HP tidak dapat membuka alamat, izinkan Java pada Windows Firewall (jaringan privat) "
                  + "saat jendela izin muncul, dan pastikan HP tidak memakai data seluler.");
        areaAlamat.setText(sb.toString());
        areaAlamat.setCaretPosition(0);
    }

    /** Alamat IPv4 komputer pada semua jaringan yang aktif (selain loopback). */
    private static java.util.List<String> alamatLokal() {
        java.util.List<String> hasil = new java.util.ArrayList<>();
        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!ni.isUp() || ni.isLoopback() || ni.isVirtual()) {
                    continue;
                }
                for (InetAddress a : Collections.list(ni.getInetAddresses())) {
                    if (a instanceof Inet4Address && !a.isLoopbackAddress()) {
                        hasil.add(a.getHostAddress());
                    }
                }
            }
        } catch (java.net.SocketException e) {
            // tidak dapat membaca antarmuka jaringan: alamat localhost tetap ditampilkan
        }
        return hasil;
    }
}
