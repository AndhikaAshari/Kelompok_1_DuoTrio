package arena7.dao.impl;

import arena7.dao.DAOException;
import arena7.dao.PembayaranDAO;
import arena7.model.Pembayaran;
import arena7.util.KoneksiDB;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class PembayaranDAOImpl implements PembayaranDAO {

    private static final String SQL_TOTAL =
            "SELECT COALESCE(SUM(nominal), 0) FROM pembayaran WHERE id_booking = ? AND jenis <> 'REFUND'";
    private static final String SQL_STATUS =
            "UPDATE booking SET status = ? WHERE id_booking = ? AND status = ?";
    private static final String SQL_SIMPAN =
            "INSERT INTO pembayaran (id_booking, jenis, nominal, id_pengguna, keterangan) VALUES (?, ?, ?, ?, ?)";

    @Override
    public BigDecimal totalDibayar(int idBooking) throws DAOException {
        try (Connection c = KoneksiDB.buka(); PreparedStatement ps = c.prepareStatement(SQL_TOTAL)) {
            ps.setInt(1, idBooking);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBigDecimal(1);
            }
        } catch (SQLException e) {
            throw new DAOException("Tidak dapat membaca data pembayaran. Pastikan MySQL di Laragon berjalan.", e);
        }
    }

    @Override
    public boolean bayar(Pembayaran p) throws DAOException {
        try (Connection c = KoneksiDB.buka()) {
            c.setAutoCommit(false);
            try {
                if (!ubahStatus(c, p)) {
                    c.rollback();
                    return false;
                }
                sisip(c, p);
                c.commit();
                return true;
            } catch (SQLException e) {
                c.rollback();
                throw new DAOException("Pembayaran gagal disimpan. Tidak ada data yang berubah.", e);
            }
        } catch (SQLException e) {
            throw new DAOException("Tidak dapat terhubung ke basis data.", e);
        }
    }

    /** Status lama ikut di WHERE sehingga dua petugas tidak dapat memproses booking yang sama. */
    static boolean ubahStatus(Connection c, Pembayaran p) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SQL_STATUS)) {
            ps.setString(1, p.statusSesudah().name());
            ps.setInt(2, p.getBooking().getIdBooking());
            ps.setString(3, p.getBooking().getStatus().name());
            return ps.executeUpdate() == 1;
        }
    }

    /** Menyisipkan baris pembayaran pada transaksi pemanggil; mengembalikan id. */
    static int sisip(Connection c, Pembayaran p) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SQL_SIMPAN, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, p.getBooking().getIdBooking());
            ps.setString(2, p.getJenis());
            ps.setBigDecimal(3, p.getNominal());
            ps.setInt(4, p.getIdPengguna());
            ps.setString(5, p.getKeterangan());
            ps.executeUpdate();
            try (ResultSet kunci = ps.getGeneratedKeys()) {
                kunci.next();
                return kunci.getInt(1);
            }
        }
    }
}
