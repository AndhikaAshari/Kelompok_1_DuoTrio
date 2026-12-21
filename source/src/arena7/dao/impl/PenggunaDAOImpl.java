package arena7.dao.impl;

import arena7.dao.DAOException;
import arena7.dao.PenggunaDAO;
import arena7.model.Pengguna;
import arena7.model.PenggunaFactory;
import arena7.util.KoneksiDB;
import arena7.util.PasswordUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class PenggunaDAOImpl implements PenggunaDAO {

    private static final String SQL_LOGIN =
            "SELECT id_pengguna, username, password_hash, salt, nama_lengkap, peran "
            + "FROM pengguna WHERE username = ? AND aktif = 1";

    @Override
    public Pengguna autentikasi(String username, String sandi) throws DAOException {
        try (Connection c = KoneksiDB.buka();
             PreparedStatement ps = c.prepareStatement(SQL_LOGIN)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                if (!PasswordUtil.cocok(sandi, rs.getString("salt"), rs.getString("password_hash"))) {
                    return null;
                }
                return PenggunaFactory.buat(rs.getInt("id_pengguna"), rs.getString("username"),
                        rs.getString("nama_lengkap"), rs.getString("peran"));
            }
        } catch (SQLException e) {
            throw new DAOException("Tidak dapat terhubung ke basis data. Pastikan MySQL di Laragon sudah berjalan "
                    + "dan db.properties benar.", e);
        }
    }
}
