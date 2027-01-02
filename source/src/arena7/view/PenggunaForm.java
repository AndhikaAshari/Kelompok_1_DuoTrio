package arena7.view;

import arena7.dao.impl.PenggunaDAOImpl;
import arena7.model.Pengguna;
import arena7.service.PenggunaService;
import arena7.service.ValidasiException;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/** Kelola akun pengguna aplikasi (khusus Admin). */
public class PenggunaForm extends JFrame {

    private final Pengguna pengguna;
    private final PenggunaService service = new PenggunaService(new PenggunaDAOImpl());
    private final DefaultTableModel model =
            new DefaultTableModel(new String[]{"Username", "Nama lengkap", "Peran", "Aktif"}, 0);
    private final JTable tabel = new JTable(model);
    private final List<Object[]> data = new ArrayList<>();
    private final JTextField txtUser = new JTextField(10);
    private final JPasswordField txtSandi = new JPasswordField(10);
    private final JTextField txtNama = new JTextField(14);
    private final JComboBox<String> cmbPeran = new JComboBox<>(new String[]{"PETUGAS", "ADMIN"});

    public PenggunaForm(Pengguna pengguna) {
        super("Arena 7 - Kelola Pengguna");
        this.pengguna = pengguna;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel root = new JPanel(new BorderLayout(0, 8));
        root.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        tabel.setFillsViewportHeight(true);
        tabel.setDefaultEditor(Object.class, null);
        JScrollPane gulung = new JScrollPane(tabel);
        gulung.setPreferredSize(new Dimension(700, 180));
        root.add(gulung, BorderLayout.CENTER);

        JPanel isian = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        isian.add(new JLabel("Username")); isian.add(txtUser);
        isian.add(new JLabel("Sandi")); isian.add(txtSandi);
        isian.add(new JLabel("Nama")); isian.add(txtNama);
        isian.add(cmbPeran);
        JButton tambah = new JButton("Tambah Pengguna");
        JButton aktif = new JButton("Aktif/Nonaktifkan Terpilih");
        JPanel tombol = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        tombol.add(tambah);
        tombol.add(aktif);
        JPanel bawah = new JPanel(new GridLayout(0, 1));
        bawah.add(isian);
        bawah.add(tombol);
        root.add(bawah, BorderLayout.SOUTH);
        setContentPane(root);
        tambah.addActionListener(e -> tambah());
        aktif.addActionListener(e -> ubahAktif());
        pack();
        setLocationRelativeTo(null);
        muat();
    }

    private void muat() {
        TugasLatar.jalankan(service::daftar, hasil -> {
            data.clear();
            data.addAll(hasil);
            model.setRowCount(0);
            for (Object[] r : hasil) {
                model.addRow(new Object[]{r[1], r[2], r[3], (Boolean) r[4] ? "Ya" : "Tidak"});
            }
        }, sebab -> TugasLatar.tampilkanKesalahan(this, sebab));
    }

    private void tambah() {
        final String u = txtUser.getText(), s = new String(txtSandi.getPassword()), n = txtNama.getText(),
                p = String.valueOf(cmbPeran.getSelectedItem());
        TugasLatar.jalankan(() -> {
            service.tambah(u, s, n, p);
            return null;
        }, x -> {
            JOptionPane.showMessageDialog(this, "Pengguna tersimpan.");
            txtUser.setText("");
            txtSandi.setText("");
            txtNama.setText("");
            muat();
        }, sebab -> TugasLatar.tampilkanKesalahan(this, sebab));
    }

    private void ubahAktif() {
        int i = tabel.getSelectedRow();
        if (i < 0) {
            TugasLatar.tampilkanKesalahan(this, new ValidasiException("Pilih pengguna pada tabel."));
            return;
        }
        final int id = (Integer) data.get(i)[0];
        final boolean baru = !(Boolean) data.get(i)[4];
        TugasLatar.jalankan(() -> {
            service.ubahAktif(id, baru, pengguna.getId());
            return null;
        }, x -> muat(), sebab -> TugasLatar.tampilkanKesalahan(this, sebab));
    }
}
