package arena7.dao.impl;

import arena7.dao.DAOException;
import arena7.dao.LapanganDAO;
import arena7.model.Lapangan;
import arena7.util.KoneksiDB;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class LapanganDAOImpl implements LapanganDAO {

    private static final String SQL_AKTIF =
            "SELECT id_lapangan, nama_lapangan, jenis_lantai, aktif FROM lapangan WHERE aktif = 1 ORDER BY nama_lapangan";

    @Override
    public List<Lapangan> daftarAktif() throws DAOException {
        try (Connection c = KoneksiDB.buka();
             PreparedStatement ps = c.prepareStatement(SQL_AKTIF);
             ResultSet rs = ps.executeQuery()) {
            List<Lapangan> hasil = new ArrayList<>();
            while (rs.next()) {
                hasil.add(new Lapangan(rs.getInt("id_lapangan"), rs.getString("nama_lapangan"),
                        rs.getString("jenis_lantai"), rs.getBoolean("aktif")));
            }
            return hasil;
        } catch (SQLException e) {
            throw new DAOException("Tidak dapat membaca data lapangan. Pastikan MySQL di Laragon berjalan.", e);
        }
    }
}
