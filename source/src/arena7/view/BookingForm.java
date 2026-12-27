package arena7.view;

import arena7.dao.impl.BookingDAOImpl;
import arena7.dao.impl.LapanganDAOImpl;
import arena7.dao.impl.PelangganDAOImpl;
import arena7.dao.impl.TarifDAOImpl;
import arena7.model.Booking;
import arena7.model.Lapangan;
import arena7.model.Pelanggan;
import arena7.model.Pengguna;
import arena7.model.RencanaBooking;
import arena7.model.StatusBooking;
import arena7.service.BookingService;
import arena7.service.LapanganService;
import arena7.service.PelangganService;
import arena7.service.ValidasiException;
import arena7.util.Format;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Form booking lapangan (P1) dan pencarian booking (F5).
 * Form tidak berisi SQL: semua melalui service dan DAO, dijalankan lewat TugasLatar (SwingWorker).
 */
public class BookingForm extends JFrame {

    private static final DateTimeFormatter FORMAT_WAKTU = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final String SEMUA_STATUS = "Semua status";

    private final Pengguna pengguna;
    private final BookingService bookingService = new BookingService(new BookingDAOImpl(), new TarifDAOImpl());
    private final PelangganService pelangganService = new PelangganService(new PelangganDAOImpl());
    private final LapanganService lapanganService = new LapanganService(new LapanganDAOImpl());

    // --- isian booking
    private final JTextField txtCariPelanggan = new JTextField(12);
    private final JButton btnCariPelanggan = new JButton("Cari");
    private final JComboBox<Pelanggan> cmbPelanggan = new JComboBox<>();
    private final JButton btnPelangganBaru = new JButton("Baru");
    private final JComboBox<Lapangan> cmbLapangan = new JComboBox<>();
    private final JTextField txtTanggal = new JTextField(10);
    private final JComboBox<String> cmbJam = new JComboBox<>();
    private final JComboBox<Integer> cmbDurasi = new JComboBox<>(new Integer[]{1, 2, 3, 4});
    private final JLabel lblRincian = new JLabel(" ");
    private final JButton btnHitung = new JButton("Hitung Biaya");
    private final JButton btnSimpan = new JButton("Simpan Booking");
    private final JButton btnBersihkan = new JButton("Bersihkan");

    // --- pencarian (F5)
    private final JTextField txtCari = new JTextField(16);
    private final JComboBox<String> cmbStatus = new JComboBox<>();
    private final JTextField txtCariTanggal = new JTextField(10);
    private final JButton btnCari = new JButton("Cari");
    private final JButton btnReset = new JButton("Reset");
    private final BookingTableModel modelTabel = new BookingTableModel();
    private final JTable tabel = new JTable(modelTabel);
    private final JLabel lblHasil = new JLabel(" ");

    public BookingForm(Pengguna pengguna) {
        super("Arena 7 - Booking Lapangan");
        this.pengguna = pengguna;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        for (int h = 8; h <= 22; h++) {
            cmbJam.addItem(String.format("%02d:00", h));
        }
        cmbJam.setSelectedItem("19:00");
        txtTanggal.setText(LocalDate.now().plusDays(1).toString());
        txtTanggal.setToolTipText("Format yyyy-MM-dd, misalnya 2026-12-30");
        txtCariTanggal.setToolTipText("Kosongkan untuk semua tanggal. Format yyyy-MM-dd, misalnya 2026-12-30");
        cmbStatus.addItem(SEMUA_STATUS);
        for (StatusBooking s : StatusBooking.values()) {
            cmbStatus.addItem(s.name());
        }

        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        root.add(buatPanelBooking(), BorderLayout.NORTH);
        root.add(buatPanelPencarian(), BorderLayout.CENTER);
        setContentPane(root);
        pasangEvent();
        pack();
        setLocationRelativeTo(null);

        muatDataAwal();
    }

    // =================================================================== tampilan

    private JPanel buatPanelBooking() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(BorderFactory.createTitledBorder("Booking Baru"));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 4, 4);
        g.anchor = GridBagConstraints.WEST;

        g.gridy = 0;
        g.gridx = 0; p.add(new JLabel("Pelanggan"), g);
        JPanel barisPelanggan = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        barisPelanggan.add(txtCariPelanggan);
        barisPelanggan.add(btnCariPelanggan);
        cmbPelanggan.setPrototypeDisplayValue(new Pelanggan(0, "Nama Pelanggan Panjang Sekali", "081234567890", null));
        barisPelanggan.add(cmbPelanggan);
        barisPelanggan.add(btnPelangganBaru);
        g.gridx = 1; g.gridwidth = 5; p.add(barisPelanggan, g);

        g.gridwidth = 1; g.gridy = 1;
        g.gridx = 0; p.add(new JLabel("Lapangan"), g);
        cmbLapangan.setPrototypeDisplayValue(new Lapangan(0, "Lapangan 99", "Interlock", true));
        g.gridx = 1; p.add(cmbLapangan, g);
        g.gridx = 2; p.add(new JLabel("Tanggal (yyyy-MM-dd)"), g);
        g.gridx = 3; p.add(txtTanggal, g);

        g.gridy = 2;
        g.gridx = 0; p.add(new JLabel("Jam mulai"), g);
        g.gridx = 1; p.add(cmbJam, g);
        g.gridx = 2; p.add(new JLabel("Durasi (jam)"), g);
        g.gridx = 3; p.add(cmbDurasi, g);

        lblRincian.setFont(lblRincian.getFont().deriveFont(Font.BOLD));
        g.gridy = 3; g.gridx = 0; g.gridwidth = 6; p.add(lblRincian, g);

        JPanel tombol = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        tombol.add(btnHitung);
        tombol.add(btnSimpan);
        tombol.add(btnBersihkan);
        g.gridy = 4; p.add(tombol, g);
        return p;
    }

    private JPanel buatPanelPencarian() {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setBorder(BorderFactory.createTitledBorder("Cari Booking"));

        JPanel filter = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        filter.add(new JLabel("Nama / kode"));
        filter.add(txtCari);
        filter.add(new JLabel("Status"));
        filter.add(cmbStatus);
        filter.add(new JLabel("Tanggal"));
        filter.add(txtCariTanggal);
        filter.add(btnCari);
        filter.add(btnReset);
        p.add(filter, BorderLayout.NORTH);

        tabel.setFillsViewportHeight(true);
        tabel.setAutoCreateRowSorter(true);
        JScrollPane gulung = new JScrollPane(tabel);
        gulung.setPreferredSize(new Dimension(760, 190));
        p.add(gulung, BorderLayout.CENTER);
        p.add(lblHasil, BorderLayout.SOUTH);
        return p;
    }

    // =================================================================== event

    private void pasangEvent() {
        btnCariPelanggan.addActionListener(e -> cariPelanggan());
        txtCariPelanggan.addActionListener(e -> cariPelanggan());
        btnPelangganBaru.addActionListener(e -> dialogPelangganBaru("", "", ""));
        btnHitung.addActionListener(e -> hitung());
        btnSimpan.addActionListener(e -> simpan());
        btnBersihkan.addActionListener(e -> bersihkan());
        btnCari.addActionListener(e -> muatTabel());
        txtCari.addActionListener(e -> muatTabel());
        txtCariTanggal.addActionListener(e -> muatTabel());
        btnReset.addActionListener(e -> {
            txtCari.setText("");
            txtCariTanggal.setText("");
            cmbStatus.setSelectedIndex(0);
            muatTabel();
        });
    }

    private void muatDataAwal() {
        TugasLatar.jalankan(lapanganService::daftarAktif, daftar -> {
            cmbLapangan.removeAllItems();
            for (Lapangan l : daftar) {
                cmbLapangan.addItem(l);
            }
        }, sebab -> TugasLatar.tampilkanKesalahan(this, sebab));
        cariPelanggan();
        muatTabel();
    }

    private void cariPelanggan() {
        final String kata = txtCariPelanggan.getText();                 // dibaca di EDT
        TugasLatar.jalankan(() -> pelangganService.cari(kata), daftar -> {
            cmbPelanggan.removeAllItems();
            for (Pelanggan p : daftar) {
                cmbPelanggan.addItem(p);
            }
            if (daftar.isEmpty()) {
                lblRincian.setText("Pelanggan tidak ditemukan. Gunakan tombol Baru untuk mendaftarkan.");
            }
        }, sebab -> TugasLatar.tampilkanKesalahan(this, sebab));
    }

    private void dialogPelangganBaru(String nama, String telepon, String email) {
        JTextField fNama = new JTextField(nama, 20);
        JTextField fTelepon = new JTextField(telepon, 20);
        JTextField fEmail = new JTextField(email, 20);
        JPanel isi = new JPanel(new GridLayout(0, 2, 6, 6));
        isi.add(new JLabel("Nama")); isi.add(fNama);
        isi.add(new JLabel("No. telepon")); isi.add(fTelepon);
        isi.add(new JLabel("Email (opsional)")); isi.add(fEmail);
        if (JOptionPane.showConfirmDialog(this, isi, "Pelanggan Baru", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        final String n = fNama.getText(), t = fTelepon.getText(), em = fEmail.getText();   // baca di EDT
        TugasLatar.jalankan(() -> pelangganService.tambah(n, t, em), baru -> {
            cmbPelanggan.addItem(baru);
            cmbPelanggan.setSelectedItem(baru);
            JOptionPane.showMessageDialog(this, "Pelanggan " + baru.getNama() + " berhasil disimpan.",
                    "Berhasil", JOptionPane.INFORMATION_MESSAGE);
        }, sebab -> {
            TugasLatar.tampilkanKesalahan(this, sebab);
            if (sebab instanceof ValidasiException) {
                dialogPelangganBaru(n, t, em);                 // buka lagi dengan isian sebelumnya
            }
        });
    }

    private void hitung() {
        final int idPelanggan = idPelangganTerpilih(), idLapangan = idLapanganTerpilih();
        final String tanggal = txtTanggal.getText(), jam = String.valueOf(cmbJam.getSelectedItem()),
                durasi = String.valueOf(cmbDurasi.getSelectedItem());
        TugasLatar.jalankan(
                () -> bookingService.susunBooking(idPelanggan, idLapangan, tanggal, jam, durasi, pengguna.getId()),
                this::tampilkanRincian, sebab -> TugasLatar.tampilkanKesalahan(this, sebab));
    }

    private void simpan() {
        final int idPelanggan = idPelangganTerpilih(), idLapangan = idLapanganTerpilih();
        final String tanggal = txtTanggal.getText(), jam = String.valueOf(cmbJam.getSelectedItem()),
                durasi = String.valueOf(cmbDurasi.getSelectedItem());
        btnSimpan.setEnabled(false);
        TugasLatar.jalankan(
                () -> bookingService.buatBooking(idPelanggan, idLapangan, tanggal, jam, durasi, pengguna.getId()),
                rencana -> {
                    btnSimpan.setEnabled(true);
                    tampilkanRincian(rencana);
                    // Pesan sukses hanya tampil setelah penyimpanan terkonfirmasi (callback berhasil)
                    JOptionPane.showMessageDialog(this, "Booking berhasil disimpan.\nKode: "
                            + rencana.getBooking().getKodeBooking() + "\nStatus: MENUNGGU_DP\nDP "
                            + Format.rupiah(rencana.getBooking().hitungDp()) + " harus dibayar sebelum "
                            + rencana.getBooking().getBatasDp().format(FORMAT_WAKTU) + ".",
                            "Berhasil", JOptionPane.INFORMATION_MESSAGE);
                    muatTabel();
                },
                sebab -> {
                    btnSimpan.setEnabled(true);
                    TugasLatar.tampilkanKesalahan(this, sebab);
                });
    }

    private void tampilkanRincian(RencanaBooking r) {
        Booking b = r.getBooking();
        lblRincian.setText("Total biaya: " + Format.rupiah(b.getTotalBiaya())
                + "    |    DP (30%): " + Format.rupiah(b.hitungDp())
                + "    |    Batas DP: " + b.getBatasDp().format(FORMAT_WAKTU)
                + (b.getKodeBooking() != null ? "    |    Kode: " + b.getKodeBooking() : ""));
    }

    private void bersihkan() {
        txtTanggal.setText(LocalDate.now().plusDays(1).toString());
        cmbJam.setSelectedItem("19:00");
        cmbDurasi.setSelectedIndex(0);
        lblRincian.setText(" ");
    }

    private int idPelangganTerpilih() {
        Pelanggan p = (Pelanggan) cmbPelanggan.getSelectedItem();
        return p == null ? 0 : p.getIdPelanggan();
    }

    private int idLapanganTerpilih() {
        Lapangan l = (Lapangan) cmbLapangan.getSelectedItem();
        return l == null ? 0 : l.getIdLapangan();
    }

    private void muatTabel() {
        final String kata = txtCari.getText();                          // dibaca di EDT
        final String tanggal = txtCariTanggal.getText();
        final StatusBooking status = cmbStatus.getSelectedIndex() <= 0
                ? null : StatusBooking.values()[cmbStatus.getSelectedIndex() - 1];
        TugasLatar.jalankan(() -> bookingService.cari(kata, status, tanggal), hasil -> {
            modelTabel.setData(hasil);
            lblHasil.setText(hasil.isEmpty() ? "Data booking tidak ditemukan." : hasil.size() + " booking ditemukan.");
        }, sebab -> {
            modelTabel.setData(java.util.Collections.emptyList());
            lblHasil.setText(" ");
            TugasLatar.tampilkanKesalahan(this, sebab);
        });
    }
}
