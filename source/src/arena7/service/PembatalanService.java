package arena7.service;

import arena7.dao.BookingDAO;
import arena7.dao.DAOException;
import arena7.dao.PembatalanDAO;
import arena7.dao.PembayaranDAO;
import arena7.model.AturanRefund;
import arena7.model.Booking;
import arena7.model.RencanaPembatalan;
import arena7.model.StatusBooking;

import java.time.Clock;
import java.time.LocalDateTime;

/** Aturan bisnis P4: pembatalan oleh petugas beserta refund; slot kembali tersedia. */
public class PembatalanService {

    private final BookingDAO bookingDAO;
    private final PembayaranDAO pembayaranDAO;
    private final PembatalanDAO pembatalanDAO;
    private final Clock jam;

    public PembatalanService(BookingDAO bookingDAO, PembayaranDAO pembayaranDAO, PembatalanDAO pembatalanDAO) {
        this(bookingDAO, pembayaranDAO, pembatalanDAO, Clock.systemDefaultZone());
    }

    public PembatalanService(BookingDAO bookingDAO, PembayaranDAO pembayaranDAO, PembatalanDAO pembatalanDAO,
                             Clock jam) {
        this.bookingDAO = bookingDAO;
        this.pembayaranDAO = pembayaranDAO;
        this.pembatalanDAO = pembatalanDAO;
        this.jam = jam;
    }

    public RencanaPembatalan susun(String kodeBooking) throws ValidasiException, DAOException {
        if (kodeBooking == null || kodeBooking.trim().isEmpty()) {
            throw new ValidasiException("Pilih booking pada tabel terlebih dahulu.");
        }
        Booking b = bookingDAO.cariByKode(kodeBooking.trim());
        if (b == null) {
            throw new ValidasiException("Booking tidak ditemukan.");
        }
        if (b.getStatus() == StatusBooking.DIBATALKAN) {
            throw new ValidasiException("Booking ini sudah dibatalkan.");
        }
        LocalDateTime sekarang = LocalDateTime.now(jam);
        if (!sekarang.isBefore(b.waktuMain())) {
            throw new ValidasiException("Booking yang jam mainnya sudah lewat tidak dapat dibatalkan.");
        }
        return new RencanaPembatalan(b, pembayaranDAO.totalDibayar(b.getIdBooking()),
                AturanRefund.persen(sekarang, b.waktuMain()));
    }

    public RencanaPembatalan batalkan(String kodeBooking, String alasan, int idPengguna)
            throws ValidasiException, DAOException {
        String a = alasan == null ? "" : alasan.trim();
        if (a.length() < 5 || a.length() > 200) {
            throw new ValidasiException("Alasan pembatalan wajib diisi, 5 sampai 200 karakter.");
        }
        RencanaPembatalan r = susun(kodeBooking);
        if (!pembatalanDAO.batalkan(r, a, idPengguna)) {
            throw new ValidasiException("Status booking sudah berubah. Muat ulang daftar booking.");
        }
        return r;
    }
}
