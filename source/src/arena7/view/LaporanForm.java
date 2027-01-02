package arena7.view;

import arena7.dao.impl.LaporanDAOImpl;
import arena7.model.HasilLaporan;
import arena7.service.JenisLaporan;
import arena7.service.LaporanOkupansi;
import arena7.service.LaporanPendapatan;
import arena7.service.ValidasiException;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.print.PrinterException;
import java.text.MessageFormat;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/** Laporan berparameter (F6): tampil di tabel, pratinjau, lalu cetak dengan fasilitas cetak Swing. */
public class LaporanForm extends JFrame {

    private final JComboBox<String> cmbJenis = new JComboBox<>(new String[]{"Pendapatan", "Okupansi Lapangan"});
    private final JenisLaporan[] jenis = {
            new LaporanPendapatan(new LaporanDAOImpl()), new LaporanOkupansi(new LaporanDAOImpl())};
    private final JTextField txtDari = new JTextField(LocalDate.now().withDayOfMonth(1).toString(), 10);
    private final JTextField txtSampai = new JTextField(LocalDate.now().toString(), 10);
    private final JTable tabel = new JTable();
    private final JLabel lblRingkasan = new JLabel(" ");
    private final JButton btnPratinjau = new JButton("Pratinjau & Cetak");
    private HasilLaporan hasil;

    public LaporanForm() {
        super("Arena 7 - Laporan");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel root = new JPanel(new BorderLayout(0, 8));
        root.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        JPanel atas = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        JButton tampil = new JButton("Tampilkan");
        atas.add(cmbJenis);
        atas.add(new JLabel("Dari"));
        atas.add(txtDari);
        atas.add(new JLabel("Sampai"));
        atas.add(txtSampai);
        atas.add(tampil);
        atas.add(btnPratinjau);
        root.add(atas, BorderLayout.NORTH);
        tabel.setFillsViewportHeight(true);
        tabel.setDefaultEditor(Object.class, null);
        JScrollPane gulung = new JScrollPane(tabel);
        gulung.setPreferredSize(new Dimension(760, 300));
        root.add(gulung, BorderLayout.CENTER);
        lblRingkasan.setFont(lblRingkasan.getFont().deriveFont(Font.BOLD));
        root.add(lblRingkasan, BorderLayout.SOUTH);
        setContentPane(root);
        btnPratinjau.setEnabled(false);
        tampil.addActionListener(e -> tampilkan());
        btnPratinjau.addActionListener(e -> pratinjau());
        pack();
        setLocationRelativeTo(null);
    }

    private void tampilkan() {
        final LocalDate dari, sampai;
        try {
            dari = LocalDate.parse(txtDari.getText().trim());
            sampai = LocalDate.parse(txtSampai.getText().trim());
        } catch (DateTimeParseException e) {
            TugasLatar.tampilkanKesalahan(this, new ValidasiException("Tanggal harus berformat yyyy-MM-dd."));
            return;
        }
        if (sampai.isBefore(dari) || dari.plusYears(1).isBefore(sampai)) {
            TugasLatar.tampilkanKesalahan(this, new ValidasiException(
                    "Tanggal akhir tidak boleh sebelum tanggal awal, dan rentang maksimal 1 tahun."));
            return;
        }
        final JenisLaporan laporan = jenis[cmbJenis.getSelectedIndex()];
        btnPratinjau.setEnabled(false);
        TugasLatar.jalankan(() -> laporan.susun(dari, sampai), h -> {
            hasil = h;
            tabel.setModel(new DefaultTableModel(h.getBaris().toArray(new String[0][]), h.getKolom()));
            lblRingkasan.setText(h.getBaris().isEmpty() ? "Tidak ada data pada periode ini." : h.getRingkasan());
            btnPratinjau.setEnabled(!h.getBaris().isEmpty());
        }, sebab -> TugasLatar.tampilkanKesalahan(this, sebab));
    }

    /** Pratinjau berisi judul, parameter, data, dan total; tombol Cetak membuka dialog cetak sistem. */
    private void pratinjau() {
        JTextArea area = new JTextArea(teks(hasil), 24, 90);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 10));
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        String[] pilihan = {"Cetak", "Tutup"};
        int p = JOptionPane.showOptionDialog(this, new JScrollPane(area), "Pratinjau Laporan",
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, pilihan, pilihan[1]);
        if (p != 0) {
            return;
        }
        try {
            area.print(null, new MessageFormat("Halaman {0}"));
        } catch (PrinterException e) {
            JOptionPane.showMessageDialog(this, "Laporan gagal dicetak: " + e.getMessage(), "Cetak",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private static String teks(HasilLaporan h) {
        StringBuilder sb = new StringBuilder(h.getJudul()).append('\n').append(h.getParameter()).append("\n\n");
        baris(sb, h.getKolom());
        sb.append(new String(new char[5 * 17]).replace('\0', '-')).append('\n');
        h.getBaris().forEach(b -> baris(sb, b));
        return sb.append('\n').append(h.getRingkasan().replace(" | ", "\n")).toString();
    }

    private static void baris(StringBuilder sb, String[] isi) {
        for (String s : isi) {
            sb.append(String.format("%-17s", s));
        }
        sb.append('\n');
    }
}
