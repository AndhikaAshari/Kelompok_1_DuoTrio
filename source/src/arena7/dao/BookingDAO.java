package arena7.dao;

import arena7.model.Booking;
import arena7.model.DetailBooking;
import arena7.model.RingkasanBooking;
import arena7.model.StatusBooking;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Kontrak akses data booking. Implementasi JDBC ada di arena7.dao.impl.BookingDAOImpl. */
public interface BookingDAO {

    /** Aturan AB-03: true bila ada booking aktif (bukan DIBATALKAN) yang tumpang tindih. */
    boolean adaBentrok(int idLapangan, LocalDate tanggal, LocalTime mulai, LocalTime selesai) throws DAOException;

    /**
     * Menyimpan header dan detail dalam satu transaksi, lalu mengisi id dan kode booking.
     * @throws SlotBentrokException bila slot terisi saat transaksi berjalan
     */
    void simpan(Booking booking, List<DetailBooking> detail) throws DAOException;

    /** @return booking dengan kode tersebut, atau null bila tidak ada. */
    Booking cariByKode(String kodeBooking) throws DAOException;

    /**
     * Mengubah status hanya bila status saat ini masih sama dengan {@code dari} (mencegah tabrakan dua petugas).
     * @return true bila tepat satu baris berubah
     */
    boolean ubahStatus(int idBooking, StatusBooking dari, StatusBooking ke) throws DAOException;

    /**
     * Pencarian booking (F5). Parameter yang null/kosong diabaikan.
     * @param kata nama pelanggan atau kode booking (sebagian)
     */
    List<RingkasanBooking> cari(String kata, StatusBooking status, LocalDate tanggal) throws DAOException;
}
