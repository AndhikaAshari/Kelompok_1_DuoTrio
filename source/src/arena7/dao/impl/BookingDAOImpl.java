package arena7.dao.impl;

import arena7.dao.BookingDAO;
import arena7.dao.DAOException;
import arena7.dao.SlotBentrokException;
import arena7.model.Booking;
import arena7.model.DetailBooking;
import arena7.model.RingkasanBooking;
import arena7.model.StatusBooking;
import arena7.model.SumberBooking;
import arena7.util.KoneksiDB;
import arena7.util.SqlUtil;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLTransactionRollbackException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public class BookingDAOImpl implements BookingDAO {

    private static final String PESAN_KONEKSI =
            "Tidak dapat mengakses data booking. Pastikan MySQL di Laragon berjalan dan db.properties benar.";

    /** Aturan AB-03: mulai_baru < selesai_lama DAN selesai_baru > mulai_lama, booking DIBATALKAN diabaikan. */
    private static final String SQL_BENTROK =
            "SELECT id_booking FROM booking WHERE id_lapangan = ? AND tanggal_main = ? "
            + "AND status <> 'DIBATALKAN' AND jam_mulai < ? AND jam_selesai > ? LIMIT 1";

    private static final String SQL_KODE_BERIKUTNYA =
            "SELECT COALESCE(MAX(CAST(SUBSTRING(kode_booking, 13) AS UNSIGNED)), 0) + 1 "
            + "FROM booking WHERE kode_booking LIKE ?";

    private static final String SQL_INSERT_HEADER =
            "INSERT INTO booking (kode_booking, id_pelanggan, id_lapangan, tanggal_main, jam_mulai, jam_selesai, "
            + "total_biaya, status, batas_dp, id_pengguna, sumber) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String SQL_INSERT_DETAIL =
            "INSERT INTO detail_booking (id_booking, jam_mulai, jam_selesai, jenis_tarif, harga) VALUES (?, ?, ?, ?, ?)";

    private static final String SQL_PILIH_BOOKING =
            "SELECT b.id_booking, b.kode_booking, b.id_pelanggan, b.id_lapangan, b.tanggal_main, b.jam_mulai, "
            + "b.jam_selesai, b.total_biaya, b.status, b.batas_dp, b.id_pengguna, b.sumber "
            + "FROM booking b WHERE b.kode_booking = ?";

    private static final String SQL_UBAH_STATUS =
            "UPDATE booking SET status = ? WHERE id_booking = ? AND status = ?";

    private static final String SQL_JAM_TERISI =
            "SELECT jam_mulai, jam_selesai FROM booking "
            + "WHERE id_lapangan = ? AND tanggal_main = ? AND status <> 'DIBATALKAN'";

    private static final String SQL_BATAL_STATUS =
            "UPDATE booking SET status = 'DIBATALKAN' WHERE id_booking = ? AND status = 'MENUNGGU_DP'";

    private static final String SQL_BATAL_CATAT =
            "INSERT INTO pembatalan (id_booking, waktu_batal, alasan, persen_refund, nominal_refund, otomatis, "
            + "id_pengguna, id_pembayaran_refund) VALUES (?, NOW(), ?, 0, 0, ?, NULL, NULL)";

    private static final String SQL_RINGKASAN =
            "SELECT b.id_booking, b.kode_booking, p.nama AS nama_pelanggan, l.nama_lapangan, b.tanggal_main, "
            + "b.jam_mulai, b.jam_selesai, b.total_biaya, b.status, b.sumber, b.batas_dp "
            + "FROM booking b JOIN pelanggan p ON p.id_pelanggan = b.id_pelanggan "
            + "JOIN lapangan l ON l.id_lapangan = b.id_lapangan WHERE 1 = 1";

    // ------------------------------------------------------------------ cek bentrok

    @Override
    public boolean adaBentrok(int idLapangan, LocalDate tanggal, LocalTime mulai, LocalTime selesai)
            throws DAOException {
        try (Connection c = KoneksiDB.buka()) {
            return bentrok(c, idLapangan, tanggal, mulai, selesai, false);
        } catch (SQLException e) {
            throw new DAOException(PESAN_KONEKSI, e);
        }
    }

    /** @param kunci true menambah FOR UPDATE agar dua transaksi tidak lolos bersamaan pada slot yang sama */
    private boolean bentrok(Connection c, int idLapangan, LocalDate tanggal, LocalTime mulai, LocalTime selesai,
                            boolean kunci) throws SQLException {
        String sql = kunci ? SQL_BENTROK + " FOR UPDATE" : SQL_BENTROK;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, idLapangan);
            ps.setDate(2, Date.valueOf(tanggal));
            ps.setTime(3, Time.valueOf(selesai));   // jam_mulai(lama) < selesai(baru)
            ps.setTime(4, Time.valueOf(mulai));     // jam_selesai(lama) > mulai(baru)
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    // ------------------------------------------------------------------ simpan (transaksi)

    @Override
    public void simpan(Booking booking, List<DetailBooking> detail) throws DAOException {
        try (Connection c = KoneksiDB.buka()) {
            c.setAutoCommit(false);
            try {
                if (bentrok(c, booking.getIdLapangan(), booking.getTanggalMain(), booking.getJamMulai(),
                        booking.getJamSelesai(), true)) {
                    throw new SlotBentrokException("Slot lapangan sudah terisi booking lain.");
                }
                String kode = buatKode(c, booking.getTanggalMain());
                int id = sisipHeader(c, booking, kode);
                sisipDetail(c, id, detail);
                c.commit();
                booking.setIdBooking(id);
                booking.setKodeBooking(kode);
            } catch (SQLException | SlotBentrokException e) {
                c.rollback();                                // header dan detail batal bersama
                if (e instanceof SlotBentrokException) {
                    throw (SlotBentrokException) e;
                }
                // Dua petugas menyimpan slot yang sama bersamaan: MySQL menggagalkan satu transaksi (deadlock).
                // Pemeriksaan ulang (dengan kunci, menunggu pemenang commit) memastikan petugas yang kalah
                // mendapat pesan "slot terisi", bukan pesan kesalahan umum.
                if (e instanceof SQLTransactionRollbackException
                        && bentrok(c, booking.getIdLapangan(), booking.getTanggalMain(), booking.getJamMulai(),
                                booking.getJamSelesai(), true)) {
                    c.rollback();
                    throw new SlotBentrokException("Slot lapangan sudah terisi booking lain.");
                }
                throw new DAOException("Booking gagal disimpan. Tidak ada data yang tersimpan.", e);
            }
        } catch (SQLException e) {
            throw new DAOException(PESAN_KONEKSI, e);
        }
    }

    private String buatKode(Connection c, LocalDate tanggalMain) throws SQLException {
        String awalan = "BK-" + tanggalMain.format(DateTimeFormatter.BASIC_ISO_DATE);   // BK-20261222
        try (PreparedStatement ps = c.prepareStatement(SQL_KODE_BERIKUTNYA)) {
            ps.setString(1, awalan + "-%");
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return String.format("%s-%03d", awalan, rs.getInt(1));
            }
        }
    }

    private int sisipHeader(Connection c, Booking b, String kode) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SQL_INSERT_HEADER, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, kode);
            ps.setInt(2, b.getIdPelanggan());
            ps.setInt(3, b.getIdLapangan());
            ps.setDate(4, Date.valueOf(b.getTanggalMain()));
            ps.setTime(5, Time.valueOf(b.getJamMulai()));
            ps.setTime(6, Time.valueOf(b.getJamSelesai()));
            ps.setBigDecimal(7, b.getTotalBiaya());
            ps.setString(8, b.getStatus().name());
            ps.setTimestamp(9, Timestamp.valueOf(b.getBatasDp()));
            if (b.getIdPengguna() > 0) {
                ps.setInt(10, b.getIdPengguna());
            } else {
                ps.setNull(10, Types.INTEGER);          // booking WEB tidak memiliki petugas pencatat
            }
            ps.setString(11, b.getSumber().name());
            ps.executeUpdate();
            try (ResultSet kunci = ps.getGeneratedKeys()) {
                kunci.next();
                return kunci.getInt(1);
            }
        }
    }

    private void sisipDetail(Connection c, int idBooking, List<DetailBooking> detail) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SQL_INSERT_DETAIL)) {
            for (DetailBooking d : detail) {
                ps.setInt(1, idBooking);
                ps.setTime(2, Time.valueOf(d.getJamMulai()));
                ps.setTime(3, Time.valueOf(d.getJamSelesai()));
                ps.setString(4, d.getJenisTarif().name());
                ps.setBigDecimal(5, d.getHarga());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    // ------------------------------------------------------------------ baca dan ubah status

    @Override
    public Booking cariByKode(String kodeBooking) throws DAOException {
        try (Connection c = KoneksiDB.buka();
             PreparedStatement ps = c.prepareStatement(SQL_PILIH_BOOKING)) {
            ps.setString(1, kodeBooking);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                Booking b = new Booking(rs.getInt("id_pelanggan"), rs.getInt("id_lapangan"),
                        rs.getDate("tanggal_main").toLocalDate(), rs.getTime("jam_mulai").toLocalTime(),
                        rs.getTime("jam_selesai").toLocalTime(), rs.getBigDecimal("total_biaya"),
                        StatusBooking.valueOf(rs.getString("status")),
                        rs.getTimestamp("batas_dp").toLocalDateTime(), rs.getInt("id_pengguna"),
                        SumberBooking.valueOf(rs.getString("sumber")));
                b.setIdBooking(rs.getInt("id_booking"));
                b.setKodeBooking(rs.getString("kode_booking"));
                return b;
            }
        } catch (SQLException e) {
            throw new DAOException(PESAN_KONEKSI, e);
        }
    }

    @Override
    public boolean ubahStatus(int idBooking, StatusBooking dari, StatusBooking ke) throws DAOException {
        if (!dari.bolehPindahKe(ke)) {
            throw new IllegalArgumentException("Status " + dari + " tidak dapat diubah menjadi " + ke + ".");
        }
        try (Connection c = KoneksiDB.buka();
             PreparedStatement ps = c.prepareStatement(SQL_UBAH_STATUS)) {
            ps.setString(1, ke.name());
            ps.setInt(2, idBooking);
            ps.setString(3, dari.name());
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DAOException("Status booking gagal diubah.", e);
        }
    }

    // ------------------------------------------------------------------ pencarian (F5)

    @Override
    public List<RingkasanBooking> cari(String kata, StatusBooking status, LocalDate tanggal) throws DAOException {
        // Hanya potongan SQL tetap yang disambung; semua nilai masukan dikirim lewat tanda tanya (?).
        StringBuilder sql = new StringBuilder(SQL_RINGKASAN);
        List<Object> nilai = new ArrayList<>();
        if (kata != null && !kata.isEmpty()) {
            sql.append(" AND (p.nama LIKE ? OR b.kode_booking LIKE ?)");
            String pola = "%" + SqlUtil.escapeLike(kata) + "%";
            nilai.add(pola);
            nilai.add(pola);
        }
        if (status != null) {
            sql.append(" AND b.status = ?");
            nilai.add(status.name());
        }
        if (tanggal != null) {
            sql.append(" AND b.tanggal_main = ?");
            nilai.add(Date.valueOf(tanggal));
        }
        sql.append(" ORDER BY b.tanggal_main DESC, b.jam_mulai DESC LIMIT 200");

        try (Connection c = KoneksiDB.buka(); PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < nilai.size(); i++) {
                ps.setObject(i + 1, nilai.get(i));
            }
            List<RingkasanBooking> hasil = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.add(new RingkasanBooking(rs.getInt("id_booking"), rs.getString("kode_booking"),
                            rs.getString("nama_pelanggan"), rs.getString("nama_lapangan"),
                            rs.getDate("tanggal_main").toLocalDate(), rs.getTime("jam_mulai").toLocalTime(),
                            rs.getTime("jam_selesai").toLocalTime(), rs.getBigDecimal("total_biaya"),
                            StatusBooking.valueOf(rs.getString("status")),
                            SumberBooking.valueOf(rs.getString("sumber")),
                            rs.getTimestamp("batas_dp").toLocalDateTime()));
                }
            }
            return hasil;
        } catch (SQLException e) {
            throw new DAOException(PESAN_KONEKSI, e);
        }
    }

    // ------------------------------------------------------------------ ketersediaan, riwayat, pembatalan

    @Override
    public Set<Integer> jamTerisi(int idLapangan, LocalDate tanggal) throws DAOException {
        try (Connection c = KoneksiDB.buka(); PreparedStatement ps = c.prepareStatement(SQL_JAM_TERISI)) {
            ps.setInt(1, idLapangan);
            ps.setDate(2, Date.valueOf(tanggal));
            Set<Integer> terisi = new TreeSet<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int mulai = rs.getTime("jam_mulai").toLocalTime().getHour();
                    int selesai = rs.getTime("jam_selesai").toLocalTime().getHour();
                    for (int jam = mulai; jam < selesai; jam++) {
                        terisi.add(jam);
                    }
                }
            }
            return terisi;
        } catch (SQLException e) {
            throw new DAOException(PESAN_KONEKSI, e);
        }
    }

    @Override
    public List<RingkasanBooking> daftarByPelanggan(int idPelanggan) throws DAOException {
        String sql = SQL_RINGKASAN + " AND b.id_pelanggan = ? ORDER BY b.tanggal_main DESC, b.jam_mulai DESC LIMIT 100";
        try (Connection c = KoneksiDB.buka(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, idPelanggan);
            List<RingkasanBooking> hasil = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.add(new RingkasanBooking(rs.getInt("id_booking"), rs.getString("kode_booking"),
                            rs.getString("nama_pelanggan"), rs.getString("nama_lapangan"),
                            rs.getDate("tanggal_main").toLocalDate(), rs.getTime("jam_mulai").toLocalTime(),
                            rs.getTime("jam_selesai").toLocalTime(), rs.getBigDecimal("total_biaya"),
                            StatusBooking.valueOf(rs.getString("status")),
                            SumberBooking.valueOf(rs.getString("sumber")),
                            rs.getTimestamp("batas_dp").toLocalDateTime()));
                }
            }
            return hasil;
        } catch (SQLException e) {
            throw new DAOException(PESAN_KONEKSI, e);
        }
    }

    @Override
    public boolean batalkanMenungguDp(int idBooking, String alasan, boolean otomatis) throws DAOException {
        try (Connection c = KoneksiDB.buka()) {
            c.setAutoCommit(false);
            try (PreparedStatement ubah = c.prepareStatement(SQL_BATAL_STATUS);
                 PreparedStatement catat = c.prepareStatement(SQL_BATAL_CATAT)) {
                ubah.setInt(1, idBooking);
                if (ubah.executeUpdate() != 1) {          // status sudah berubah: jangan menulis apa pun
                    c.rollback();
                    return false;
                }
                catat.setInt(1, idBooking);
                catat.setString(2, alasan);
                catat.setBoolean(3, otomatis);
                catat.executeUpdate();
                c.commit();                                  // status dan catatan pembatalan bersama-sama
                return true;
            } catch (SQLException e) {
                c.rollback();
                throw new DAOException("Pembatalan gagal. Tidak ada data yang berubah.", e);
            }
        } catch (SQLException e) {
            throw new DAOException(PESAN_KONEKSI, e);
        }
    }

    @Override
    public int batalkanKedaluwarsa(java.time.LocalDateTime sekarang) throws DAOException {
        String sql = "SELECT id_booking FROM booking WHERE status = 'MENUNGGU_DP' AND batas_dp < ?";
        List<Integer> daftar = new ArrayList<>();
        try (Connection c = KoneksiDB.buka(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(sekarang));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    daftar.add(rs.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw new DAOException(PESAN_KONEKSI, e);
        }
        int jumlah = 0;
        for (int id : daftar) {
            if (batalkanMenungguDp(id, "Otomatis: DP tidak dibayar sampai batas waktu", true)) {
                jumlah++;
            }
        }
        return jumlah;
    }
}
