package arena7.dao.impl;

import arena7.dao.DAOException;
import arena7.dao.NomorSudahAdaException;
import arena7.dao.PelangganAkunDAO;
import arena7.model.AkunPelanggan;
import arena7.util.KoneksiDB;
import arena7.util.PasswordUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;

public class PelangganAkunDAOImpl implements PelangganAkunDAO {

    private static final String SQL_DAFTAR =
            "INSERT INTO pelanggan (nama, no_telepon, email, password_hash, salt) VALUES (?, ?, ?, ?, ?)";
    private static final String SQL_LOGIN =
            "SELECT id_pelanggan, nama, no_telepon, password_hash, salt FROM pelanggan "
            + "WHERE no_telepon = ? AND password_hash IS NOT NULL";

    @Override
    public AkunPelanggan daftar(String nama, String noTelepon, String email, String passwordHash, String salt)
            throws DAOException {
        try (Connection c = KoneksiDB.buka();
             PreparedStatement ps = c.prepareStatement(SQL_DAFTAR, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, nama);
            ps.setString(2, noTelepon);
            ps.setString(3, email);
            ps.setString(4, passwordHash);
            ps.setString(5, salt);
            ps.executeUpdate();
            try (ResultSet kunci = ps.getGeneratedKeys()) {
                kunci.next();
                return new AkunPelanggan(kunci.getInt(1), nama, noTelepon);
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new NomorSudahAdaException(e);
        } catch (SQLException e) {
            throw new DAOException("Pendaftaran gagal. Tidak ada data yang tersimpan.", e);
        }
    }

    @Override
    public AkunPelanggan autentikasi(String noTelepon, String sandi) throws DAOException {
        try (Connection c = KoneksiDB.buka(); PreparedStatement ps = c.prepareStatement(SQL_LOGIN)) {
            ps.setString(1, noTelepon);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                if (!PasswordUtil.cocok(sandi, rs.getString("salt"), rs.getString("password_hash"))) {
                    return null;
                }
                return new AkunPelanggan(rs.getInt("id_pelanggan"), rs.getString("nama"), rs.getString("no_telepon"));
            }
        } catch (SQLException e) {
            throw new DAOException("Tidak dapat terhubung ke basis data.", e);
        }
    }
}
