package arena7.dao.impl;

import arena7.dao.DAOException;
import arena7.dao.LapanganDAO;
import arena7.model.Lapangan;
import arena7.util.KoneksiDB;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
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

    private static final String SQL_DENGAN_TARIF =
            "SELECT l.id_lapangan, l.nama_lapangan, l.jenis_lantai, l.aktif, s.harga_per_jam, m.harga_per_jam "
            + "FROM lapangan l LEFT JOIN tarif s ON s.id_lapangan = l.id_lapangan AND s.jenis = 'SIANG' "
            + "LEFT JOIN tarif m ON m.id_lapangan = l.id_lapangan AND m.jenis = 'MALAM' ORDER BY l.nama_lapangan";
    private static final String SQL_ADA_NAMA =
            "SELECT 1 FROM lapangan WHERE nama_lapangan = ? AND id_lapangan <> ?";
    private static final String SQL_TAMBAH =
            "INSERT INTO lapangan (nama_lapangan, jenis_lantai, aktif) VALUES (?, ?, ?)";
    private static final String SQL_UBAH =
            "UPDATE lapangan SET nama_lapangan = ?, jenis_lantai = ?, aktif = ? WHERE id_lapangan = ?";
    private static final String SQL_SIMPAN_TARIF =
            "INSERT INTO tarif (id_lapangan, jenis, jam_mulai, jam_selesai, harga_per_jam) VALUES (?, ?, ?, ?, ?) "
            + "ON DUPLICATE KEY UPDATE harga_per_jam = ?";

    @Override
    public List<Object[]> daftarDenganTarif() throws DAOException {
        try (Connection c = KoneksiDB.buka();
             PreparedStatement ps = c.prepareStatement(SQL_DENGAN_TARIF);
             ResultSet rs = ps.executeQuery()) {
            List<Object[]> hasil = new ArrayList<>();
            while (rs.next()) {
                hasil.add(new Object[]{new Lapangan(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getBoolean(4)),
                        rs.getBigDecimal(5), rs.getBigDecimal(6)});
            }
            return hasil;
        } catch (SQLException e) {
            throw new DAOException("Tidak dapat membaca data lapangan.", e);
        }
    }

    @Override
    public boolean adaNama(String nama, int kecualiId) throws DAOException {
        try (Connection c = KoneksiDB.buka(); PreparedStatement ps = c.prepareStatement(SQL_ADA_NAMA)) {
            ps.setString(1, nama);
            ps.setInt(2, kecualiId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DAOException("Tidak dapat memeriksa nama lapangan.", e);
        }
    }

    @Override
    public void simpan(Lapangan l, BigDecimal siang, BigDecimal malam) throws DAOException {
        try (Connection c = KoneksiDB.buka()) {
            c.setAutoCommit(false);
            try {
                int id = simpanLapangan(c, l);
                simpanTarif(c, id, "SIANG", "08:00:00", "17:00:00", siang);
                simpanTarif(c, id, "MALAM", "17:00:00", "23:00:00", malam);
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw new DAOException("Lapangan gagal disimpan. Tidak ada data yang berubah.", e);
            }
        } catch (SQLException e) {
            throw new DAOException("Tidak dapat terhubung ke basis data.", e);
        }
    }

    private int simpanLapangan(Connection c, Lapangan l) throws SQLException {
        boolean baru = l.getIdLapangan() == 0;
        try (PreparedStatement ps = c.prepareStatement(baru ? SQL_TAMBAH : SQL_UBAH,
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, l.getNamaLapangan());
            ps.setString(2, l.getJenisLantai());
            ps.setBoolean(3, l.isAktif());
            if (!baru) {
                ps.setInt(4, l.getIdLapangan());
            }
            ps.executeUpdate();
            if (!baru) {
                return l.getIdLapangan();
            }
            try (ResultSet kunci = ps.getGeneratedKeys()) {
                kunci.next();
                return kunci.getInt(1);
            }
        }
    }

    private void simpanTarif(Connection c, int id, String jenis, String mulai, String selesai, BigDecimal harga)
            throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SQL_SIMPAN_TARIF)) {
            ps.setInt(1, id);
            ps.setString(2, jenis);
            ps.setString(3, mulai);
            ps.setString(4, selesai);
            ps.setBigDecimal(5, harga);
            ps.setBigDecimal(6, harga);
            ps.executeUpdate();
        }
    }
}
