package arena7.view;

import arena7.dao.impl.BookingDAOImpl;
import arena7.dao.impl.PembatalanDAOImpl;
import arena7.dao.impl.PembayaranDAOImpl;
import arena7.model.Pengguna;
import arena7.model.RencanaPembatalan;
import arena7.service.PembatalanService;
import arena7.util.Format;

import javax.swing.*;
import java.awt.*;

/** Pembatalan booking dan refund. */
public class PembatalanForm extends PilihBookingForm {

    private final PembatalanService service =
            new PembatalanService(new BookingDAOImpl(), new PembayaranDAOImpl(), new PembatalanDAOImpl());
    private final JLabel lblRincian = new JLabel("Pilih booking pada tabel.");
    private final JTextField txtAlasan = new JTextField(30);
    private final JButton btnBatal = new JButton("Batalkan Booking");

    public PembatalanForm(Pengguna pengguna) {
        super("Arena 7 - Pembatalan & Refund", pengguna);
        JPanel aksi = new JPanel(new GridLayout(0, 1, 0, 4));
        aksi.add(lblRincian);
        JPanel baris = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        baris.add(new JLabel("Alasan"));
        baris.add(txtAlasan);
        baris.add(btnBatal);
        aksi.add(baris);
        btnBatal.addActionListener(e -> batalkan());
        susun(aksi);
    }

    @Override
    protected void saatDipilih(String kode) {
        txtAlasan.setText("");
        if (kode.isEmpty()) {
            lblRincian.setText("Pilih booking pada tabel.");
            return;
        }
        TugasLatar.jalankan(() -> service.susun(kode), r -> lblRincian.setText(rincian(r)),
                sebab -> lblRincian.setText(sebab.getMessage()));
    }

    private static String rincian(RencanaPembatalan r) {
        return "Sudah dibayar " + Format.rupiah(r.getSudahDibayar()) + "  |  Refund " + r.getPersen() + "% = "
                + Format.rupiah(r.getNominalRefund());
    }

    private void batalkan() {
        final String kode = kodeTerpilih(), alasan = txtAlasan.getText();
        if (!kode.isEmpty() && JOptionPane.showConfirmDialog(this, "Batalkan booking " + kode + "?\n"
                + lblRincian.getText(), "Konfirmasi", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        btnBatal.setEnabled(false);
        TugasLatar.jalankan(() -> service.batalkan(kode, alasan, pengguna.getId()), r -> {
            btnBatal.setEnabled(true);
            JOptionPane.showMessageDialog(this, "Booking dibatalkan.\n" + rincian(r), "Berhasil",
                    JOptionPane.INFORMATION_MESSAGE);
            muat();
        }, sebab -> {
            btnBatal.setEnabled(true);
            TugasLatar.tampilkanKesalahan(this, sebab);
        });
    }
}
