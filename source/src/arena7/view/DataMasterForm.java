package arena7.view;

import arena7.dao.impl.LapanganDAOImpl;
import arena7.model.Lapangan;
import arena7.service.LapanganService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Data master lapangan dan tarif (khusus Admin). */
public class DataMasterForm extends JFrame {

    private final LapanganService service = new LapanganService(new LapanganDAOImpl());
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Lapangan", "Lantai", "Aktif", "Tarif siang", "Tarif malam"}, 0);
    private final JTable tabel = new JTable(model);
    private final List<Object[]> data = new ArrayList<>();
    private final JTextField txtNama = new JTextField(12);
    private final JTextField txtLantai = new JTextField(10);
    private final JTextField txtSiang = new JTextField(8);
    private final JTextField txtMalam = new JTextField(8);
    private final JCheckBox chkAktif = new JCheckBox("Aktif", true);
    private int idDipilih;

    public DataMasterForm() {
        super("Arena 7 - Data Master Lapangan & Tarif");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel root = new JPanel(new BorderLayout(0, 8));
        root.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        tabel.setFillsViewportHeight(true);
        tabel.setDefaultEditor(Object.class, null);
        tabel.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane gulung = new JScrollPane(tabel);
        gulung.setPreferredSize(new Dimension(700, 180));
        root.add(gulung, BorderLayout.CENTER);

        JPanel isian = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        isian.add(new JLabel("Nama")); isian.add(txtNama);
        isian.add(new JLabel("Lantai")); isian.add(txtLantai);
        isian.add(new JLabel("Siang/jam")); isian.add(txtSiang);
        isian.add(new JLabel("Malam/jam")); isian.add(txtMalam);
        isian.add(chkAktif);
        JButton simpan = new JButton("Simpan");
        JButton baru = new JButton("Baru");
        JPanel tombol = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        tombol.add(simpan);
        tombol.add(baru);
        JPanel bawah = new JPanel(new GridLayout(0, 1));
        bawah.add(isian);
        bawah.add(tombol);
        root.add(bawah, BorderLayout.SOUTH);
        setContentPane(root);

        tabel.getSelectionModel().addListSelectionListener(e -> isiDariTabel());
        baru.addActionListener(e -> kosongkan());
        simpan.addActionListener(e -> simpan());
        pack();
        setLocationRelativeTo(null);
        muat();
    }

    private void muat() {
        TugasLatar.jalankan(service::daftarDenganTarif, hasil -> {
            data.clear();
            data.addAll(hasil);
            model.setRowCount(0);
            for (Object[] r : hasil) {
                Lapangan l = (Lapangan) r[0];
                model.addRow(new Object[]{l.getNamaLapangan(), l.getJenisLantai(), l.isAktif() ? "Ya" : "Tidak",
                        angka(r[1]), angka(r[2])});
            }
        }, sebab -> TugasLatar.tampilkanKesalahan(this, sebab));
    }

    private static String angka(Object nilai) {
        return nilai == null ? "" : String.valueOf(((BigDecimal) nilai).longValue());
    }

    private void isiDariTabel() {
        int i = tabel.getSelectedRow();
        if (i < 0 || i >= data.size()) {
            return;
        }
        Lapangan l = (Lapangan) data.get(i)[0];
        idDipilih = l.getIdLapangan();
        txtNama.setText(l.getNamaLapangan());
        txtLantai.setText(l.getJenisLantai());
        chkAktif.setSelected(l.isAktif());
        txtSiang.setText(angka(data.get(i)[1]));
        txtMalam.setText(angka(data.get(i)[2]));
    }

    private void kosongkan() {
        tabel.clearSelection();
        idDipilih = 0;
        txtNama.setText("");
        txtLantai.setText("");
        txtSiang.setText("");
        txtMalam.setText("");
        chkAktif.setSelected(true);
    }

    private void simpan() {
        final int id = idDipilih;
        final String n = txtNama.getText(), l = txtLantai.getText(), s = txtSiang.getText(), m = txtMalam.getText();
        final boolean aktif = chkAktif.isSelected();
        TugasLatar.jalankan(() -> {
            service.simpan(id, n, l, aktif, s, m);
            return null;
        }, x -> {
            JOptionPane.showMessageDialog(this, "Data lapangan tersimpan.");
            kosongkan();
            muat();
        }, sebab -> TugasLatar.tampilkanKesalahan(this, sebab));
    }
}
