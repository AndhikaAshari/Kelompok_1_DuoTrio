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

    private static final String SQL_DAFTAR =
            "SELECT id_pengguna, username, nama_lengkap, peran, aktif FROM pengguna ORDER BY username";
    private static final String SQL_ADA = "SELECT 1 FROM pengguna WHERE username = ?";
    private static final String SQL_TAMBAH =
            "INSERT INTO pengguna (username, password_hash, salt, nama_lengkap, peran) VALUES (?, ?, ?, ?, ?)";
    private static final String SQL_AKTIF = "UPDATE pengguna SET aktif = ? WHERE id_pengguna = ?";

    @Override
    public java.util.List<Object[]> daftar() throws DAOException {
        try (Connection c = KoneksiDB.buka();
             PreparedStatement ps = c.prepareStatement(SQL_DAFTAR);
             ResultSet rs = ps.executeQuery()) {
            java.util.List<Object[]> hasil = new java.util.ArrayList<>();
            while (rs.next()) {
                hasil.add(new Object[]{rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4),
                        rs.getBoolean(5)});
            }
            return hasil;
        } catch (SQLException e) {
            throw new DAOException("Tidak dapat membaca data pengguna.", e);
        }
    }

    @Override
    public boolean adaUsername(String username) throws DAOException {
        try (Connection c = KoneksiDB.buka(); PreparedStatement ps = c.prepareStatement(SQL_ADA)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DAOException("Tidak dapat memeriksa username.", e);
        }
    }

    @Override
    public void tambah(String username, String hash, String salt, String nama, String peran) throws DAOException {
        try (Connection c = KoneksiDB.buka(); PreparedStatement ps = c.prepareStatement(SQL_TAMBAH)) {
            ps.setString(1, username);
            ps.setString(2, hash);
            ps.setString(3, salt);
            ps.setString(4, nama);
            ps.setString(5, peran);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DAOException("Pengguna gagal disimpan.", e);
        }
    }

    @Override
    public void ubahAktif(int idPengguna, boolean aktif) throws DAOException {
        try (Connection c = KoneksiDB.buka(); PreparedStatement ps = c.prepareStatement(SQL_AKTIF)) {
            ps.setBoolean(1, aktif);
            ps.setInt(2, idPengguna);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DAOException("Status pengguna gagal diubah.", e);
        }
    }
}
