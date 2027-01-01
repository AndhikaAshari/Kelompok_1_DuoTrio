package arena7.view;

import arena7.dao.impl.BookingDAOImpl;
import arena7.dao.impl.PembayaranDAOImpl;
import arena7.model.Pengguna;
import arena7.service.PembayaranService;
import arena7.util.Format;

import javax.swing.*;
import java.awt.*;

/** Penerimaan DP dan pelunasan. */
public class PembayaranForm extends PilihBookingForm {

    private final PembayaranService service = new PembayaranService(new BookingDAOImpl(), new PembayaranDAOImpl());
    private final JLabel lblTagihan = new JLabel("Pilih booking pada tabel.");
    private final JTextField txtNominal = new JTextField(10);
    private final JButton btnBayar = new JButton("Simpan Pembayaran");

    public PembayaranForm(Pengguna pengguna) {
        super("Arena 7 - Pembayaran (DP & Pelunasan)", pengguna);
        JPanel aksi = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        aksi.add(lblTagihan);
        aksi.add(new JLabel("Nominal diterima"));
        aksi.add(txtNominal);
        aksi.add(btnBayar);
        btnBayar.addActionListener(e -> bayar());
        susun(aksi);
    }

    @Override
    protected void saatDipilih(String kode) {
        txtNominal.setText("");
        if (kode.isEmpty()) {
            lblTagihan.setText("Pilih booking pada tabel.");
            return;
        }
        TugasLatar.jalankan(() -> service.susunTagihan(kode, pengguna.getId()),
                t -> lblTagihan.setText("Tagihan " + t.getJenis() + ": " + Format.rupiah(t.getNominal())),
                sebab -> lblTagihan.setText(sebab.getMessage()));
    }

    private void bayar() {
        final String kode = kodeTerpilih(), nominal = txtNominal.getText();
        btnBayar.setEnabled(false);
        TugasLatar.jalankan(() -> service.bayar(kode, nominal, pengguna.getId()), p -> {
            btnBayar.setEnabled(true);
            JOptionPane.showMessageDialog(this, p.getJenis() + " " + Format.rupiah(p.getNominal())
                    + " tersimpan.\nStatus booking: " + p.statusSesudah(), "Berhasil", JOptionPane.INFORMATION_MESSAGE);
            muat();
        }, sebab -> {
            btnBayar.setEnabled(true);
            TugasLatar.tampilkanKesalahan(this, sebab);
        });
    }
}
