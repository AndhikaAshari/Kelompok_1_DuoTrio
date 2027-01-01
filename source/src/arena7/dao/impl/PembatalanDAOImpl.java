package arena7.dao.impl;

import arena7.dao.DAOException;
import arena7.dao.PembatalanDAO;
import arena7.model.Booking;
import arena7.model.Refund;
import arena7.model.RencanaPembatalan;
import arena7.model.StatusBooking;
import arena7.util.KoneksiDB;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;

public class PembatalanDAOImpl implements PembatalanDAO {

    private static final String SQL_STATUS =
            "UPDATE booking SET status = ? WHERE id_booking = ? AND status = ?";
    private static final String SQL_SIMPAN =
            "INSERT INTO pembatalan (id_booking, waktu_batal, alasan, persen_refund, nominal_refund, otomatis, "
            + "id_pengguna, id_pembayaran_refund) VALUES (?, NOW(), ?, ?, ?, 0, ?, ?)";

    @Override
    public boolean batalkan(RencanaPembatalan r, String alasan, int idPengguna) throws DAOException {
        Booking b = r.getBooking();
        try (Connection c = KoneksiDB.buka()) {
            c.setAutoCommit(false);
            try (PreparedStatement ubah = c.prepareStatement(SQL_STATUS);
                 PreparedStatement catat = c.prepareStatement(SQL_SIMPAN)) {
                ubah.setString(1, StatusBooking.DIBATALKAN.name());
                ubah.setInt(2, b.getIdBooking());
                ubah.setString(3, b.getStatus().name());
                if (ubah.executeUpdate() != 1) {
                    c.rollback();
                    return false;
                }
                catat.setInt(1, b.getIdBooking());
                catat.setString(2, alasan);
                catat.setInt(3, r.getPersen());
                catat.setBigDecimal(4, r.getNominalRefund());
                catat.setInt(5, idPengguna);
                if (r.getNominalRefund().signum() > 0) {
                    Refund refund = new Refund(b, r.getNominalRefund(), r.getPersen(), idPengguna);
                    catat.setInt(6, PembayaranDAOImpl.sisip(c, refund));
                } else {
                    catat.setNull(6, Types.INTEGER);
                }
                catat.executeUpdate();
                c.commit();
                return true;
            } catch (SQLException e) {
                c.rollback();
                throw new DAOException("Pembatalan gagal. Tidak ada data yang berubah.", e);
            }
        } catch (SQLException e) {
            throw new DAOException("Tidak dapat terhubung ke basis data.", e);
        }
    }
}
