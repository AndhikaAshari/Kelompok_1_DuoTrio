package arena7.view;

import arena7.dao.impl.BookingDAOImpl;
import arena7.dao.impl.PembayaranDAOImpl;
import arena7.dao.impl.TarifDAOImpl;
import arena7.model.Pengguna;
import arena7.service.BookingService;
import arena7.service.PembayaranService;

import javax.swing.*;
import java.awt.*;
import java.util.Collections;

/**
 * Kerangka form yang bekerja pada satu booking: kotak pencarian, tabel, dan panel aksi.
 * Diwarisi PembayaranForm dan PembatalanForm agar pencarian tidak ditulis dua kali.
 */
public abstract class PilihBookingForm extends JFrame {

    protected final Pengguna pengguna;
    private final BookingService bookingService = new BookingService(new BookingDAOImpl(), new TarifDAOImpl());
    private final PembayaranService otomatis = new PembayaranService(new BookingDAOImpl(), new PembayaranDAOImpl());
    private final JTextField txtCari = new JTextField(18);
    private final BookingTableModel model = new BookingTableModel();
    private final JTable tabel = new JTable(model);
    private final JLabel lblHasil = new JLabel(" ");

    protected PilihBookingForm(String judul, Pengguna pengguna) {
        super(judul);
        this.pengguna = pengguna;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
    }

    /** Dipanggil subclass di akhir konstruktornya, setelah panel aksinya siap. */
    protected void susun(JComponent panelAksi) {
        JPanel root = new JPanel(new BorderLayout(0, 8));
        root.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        JPanel atas = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        JButton cari = new JButton("Cari");
        atas.add(new JLabel("Nama pelanggan / kode"));
        atas.add(txtCari);
        atas.add(cari);
        atas.add(lblHasil);
        root.add(atas, BorderLayout.NORTH);
        tabel.setFillsViewportHeight(true);
        tabel.setAutoCreateRowSorter(true);
        tabel.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane gulung = new JScrollPane(tabel);
        gulung.setPreferredSize(new Dimension(760, 240));
        root.add(gulung, BorderLayout.CENTER);
        root.add(panelAksi, BorderLayout.SOUTH);
        setContentPane(root);

        cari.addActionListener(e -> muat());
        txtCari.addActionListener(e -> muat());
        tabel.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                saatDipilih(kodeTerpilih());
            }
        });
        pack();
        setLocationRelativeTo(null);
        muat();
    }

    /** @return kode booking baris terpilih, atau string kosong. */
    protected String kodeTerpilih() {
        int baris = tabel.getSelectedRow();
        return baris < 0 ? "" : String.valueOf(model.getValueAt(tabel.convertRowIndexToModel(baris), 0));
    }

    /** Membatalkan yang kedaluwarsa lebih dahulu, lalu membaca ulang dari basis data. */
    protected void muat() {
        final String kata = txtCari.getText();
        TugasLatar.jalankan(() -> {
            otomatis.batalkanKedaluwarsa();
            return bookingService.cari(kata, null, "");
        }, hasil -> {
            model.setData(hasil);
            lblHasil.setText(hasil.isEmpty() ? "Data booking tidak ditemukan." : hasil.size() + " booking.");
        }, sebab -> {
            model.setData(Collections.emptyList());
            TugasLatar.tampilkanKesalahan(this, sebab);
        });
    }

    /** Reaksi saat baris dipilih (kode kosong = tidak ada pilihan). */
    protected abstract void saatDipilih(String kode);
}
