package arena7.web;

import arena7.dao.DAOException;
import arena7.service.BookingService;
import arena7.service.ValidasiException;

/** Pelanggan membatalkan booking miliknya yang masih menunggu DP (tanpa refund). Hanya POST dengan CSRF. */
public class BatalHandler extends PenangananDasar {

    private final BookingService bookingService;

    public BatalHandler(SesiManager sesiManager, BookingService bookingService) {
        super(sesiManager);
        this.bookingService = bookingService;
    }

    @Override protected String jalur() { return "/batal"; }
    @Override protected boolean butuhLogin() { return true; }
    @Override protected boolean metodeDiizinkan(String metode) { return "POST".equals(metode); }

    @Override
    protected Tanggapan tangani(Permintaan p, Sesi sesi) {
        String kode = p.form("kode");
        try {
            bookingService.batalkanOlehPelanggan(sesi.getAkun().getIdPelanggan(), kode);
            sesi.setFlash("sukses", "Booking " + kode.trim() + " berhasil dibatalkan.");
        } catch (ValidasiException e) {
            sesi.setFlash("galat", e.getMessage());
        } catch (DAOException e) {
            return layananTerganggu(sesi);
        }
        return Tanggapan.alihkan("/riwayat");
    }
}
