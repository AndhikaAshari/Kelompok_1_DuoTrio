package arena7.dao.impl;

import arena7.dao.DAOException;
import arena7.dao.PelangganDAO;
import arena7.model.Pelanggan;
import arena7.util.KoneksiDB;
import arena7.util.SqlUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class PelangganDAOImpl implements PelangganDAO {

    private static final String SQL_CARI =
            "SELECT id_pelanggan, nama, no_telepon, email FROM pelanggan "
            + "WHERE nama LIKE ? OR no_telepon LIKE ? ORDER BY nama LIMIT 50";
    private static final String SQL_ADA_TELEPON = "SELECT 1 FROM pelanggan WHERE no_telepon = ?";
    private static final String SQL_SIMPAN = "INSERT INTO pelanggan (nama, no_telepon, email) VALUES (?, ?, ?)";

    @Override
    public List<Pelanggan> cari(String kata) throws DAOException {
        String pola = "%" + SqlUtil.escapeLike(kata == null ? "" : kata) + "%";
        try (Connection c = KoneksiDB.buka(); PreparedStatement ps = c.prepareStatement(SQL_CARI)) {
            ps.setString(1, pola);
            ps.setString(2, pola);
            List<Pelanggan> hasil = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    hasil.add(new Pelanggan(rs.getInt("id_pelanggan"), rs.getString("nama"),
                            rs.getString("no_telepon"), rs.getString("email")));
                }
            }
            return hasil;
        } catch (SQLException e) {
            throw new DAOException("Tidak dapat membaca data pelanggan. Pastikan MySQL di Laragon berjalan.", e);
        }
    }

    @Override
    public boolean adaNoTelepon(String noTelepon) throws DAOException {
        try (Connection c = KoneksiDB.buka(); PreparedStatement ps = c.prepareStatement(SQL_ADA_TELEPON)) {
            ps.setString(1, noTelepon);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DAOException("Tidak dapat memeriksa nomor telepon.", e);
        }
    }

    @Override
    public Pelanggan simpan(Pelanggan baru) throws DAOException {
        try (Connection c = KoneksiDB.buka();
             PreparedStatement ps = c.prepareStatement(SQL_SIMPAN, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, baru.getNama());
            ps.setString(2, baru.getNoTelepon());
            ps.setString(3, baru.getEmail());
            ps.executeUpdate();
            try (ResultSet kunci = ps.getGeneratedKeys()) {
                kunci.next();
                return new Pelanggan(kunci.getInt(1), baru.getNama(), baru.getNoTelepon(), baru.getEmail());
            }
        } catch (SQLException e) {
            throw new DAOException("Pelanggan gagal disimpan. Tidak ada data yang tersimpan.", e);
        }
    }
}
