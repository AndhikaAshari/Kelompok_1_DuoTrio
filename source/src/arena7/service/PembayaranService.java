package arena7.service;

import arena7.dao.BookingDAO;
import arena7.dao.DAOException;
import arena7.dao.PembayaranDAO;
import arena7.model.Booking;
import arena7.model.Pelunasan;
import arena7.model.Pembayaran;
import arena7.model.PembayaranDP;
import arena7.model.StatusBooking;

import java.time.Clock;
import java.time.LocalDateTime;

/** Aturan bisnis P2 (DP) dan P3 (pelunasan), termasuk pembatalan otomatis. */
public class PembayaranService {

    private final BookingDAO bookingDAO;
    private final PembayaranDAO pembayaranDAO;
    private final Clock jam;

    public PembayaranService(BookingDAO bookingDAO, PembayaranDAO pembayaranDAO) {
        this(bookingDAO, pembayaranDAO, Clock.systemDefaultZone());
    }

    public PembayaranService(BookingDAO bookingDAO, PembayaranDAO pembayaranDAO, Clock jam) {
        this.bookingDAO = bookingDAO;
        this.pembayaranDAO = pembayaranDAO;
        this.jam = jam;
    }

    public int batalkanKedaluwarsa() throws DAOException {
        return bookingDAO.batalkanKedaluwarsa(LocalDateTime.now(jam));
    }

    /** Menentukan tagihan berikutnya dari status booking, tanpa menyimpan apa pun. */
    public Pembayaran susunTagihan(String kodeBooking, int idPengguna) throws ValidasiException, DAOException {
        if (kodeBooking == null || kodeBooking.trim().isEmpty()) {
            throw new ValidasiException("Pilih booking pada tabel terlebih dahulu.");
        }
        Booking b = bookingDAO.cariByKode(kodeBooking.trim());
        if (b == null) {
            throw new ValidasiException("Booking tidak ditemukan.");
        }
        if (b.dpLewatBatas(LocalDateTime.now(jam))) {
            batalkanKedaluwarsa();
            throw new ValidasiException("Batas pembayaran DP sudah lewat. Booking dibatalkan otomatis.");
        }
        if (b.getStatus() == StatusBooking.MENUNGGU_DP) {
            return new PembayaranDP(b, idPengguna);
        }
        if (b.getStatus() == StatusBooking.TERKONFIRMASI) {
            return new Pelunasan(b, pembayaranDAO.totalDibayar(b.getIdBooking()), idPengguna);
        }
        throw new ValidasiException("Booking berstatus " + b.getStatus() + " tidak memiliki tagihan.");
    }

    /** Uang harus pas sesuai tagihan; status berubah bersama penyimpanan pembayaran. */
    public Pembayaran bayar(String kodeBooking, String nominalTeks, int idPengguna)
            throws ValidasiException, DAOException {
        Pembayaran tagihan = susunTagihan(kodeBooking, idPengguna);
        String teks = nominalTeks == null ? "" : nominalTeks.trim();
        if (teks.isEmpty()) {
            throw new ValidasiException("Nominal bayar wajib diisi.");
        }
        if (!teks.matches("\\d{1,10}")) {
            throw new ValidasiException("Nominal harus angka tanpa titik atau koma, misalnya 90000.");
        }
        if (new java.math.BigDecimal(teks).compareTo(tagihan.getNominal()) != 0) {
            throw new ValidasiException("Nominal harus sama dengan tagihan: "
                    + arena7.util.Format.rupiah(tagihan.getNominal()) + ".");
        }
        if (!pembayaranDAO.bayar(tagihan)) {
            throw new ValidasiException("Status booking sudah berubah. Muat ulang daftar booking.");
        }
        return tagihan;
    }
}
