package arena7.dao.impl;

import arena7.dao.DAOException;
import arena7.dao.TarifDAO;
import arena7.model.JenisTarif;
import arena7.model.Tarif;
import arena7.model.TarifMalam;
import arena7.model.TarifSiang;
import arena7.util.KoneksiDB;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class TarifDAOImpl implements TarifDAO {

    private static final String SQL_TARIF =
            "SELECT t.jenis, t.harga_per_jam FROM tarif t JOIN lapangan l ON l.id_lapangan = t.id_lapangan "
            + "WHERE t.id_lapangan = ? AND l.aktif = 1 ORDER BY t.jam_mulai";

    @Override
    public List<Tarif> daftarTarif(int idLapangan) throws DAOException {
        try (Connection c = KoneksiDB.buka(); PreparedStatement ps = c.prepareStatement(SQL_TARIF)) {
            ps.setInt(1, idLapangan);
            List<Tarif> hasil = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BigDecimal harga = rs.getBigDecimal("harga_per_jam");
                    // Tipe konkret dipilih dari kolom jenis; pemanggil hanya memakai tipe Tarif (polimorfisme)
                    if (JenisTarif.valueOf(rs.getString("jenis")) == JenisTarif.SIANG) {
                        hasil.add(new TarifSiang(harga));
                    } else {
                        hasil.add(new TarifMalam(harga));
                    }
                }
            }
            return hasil;
        } catch (SQLException e) {
            throw new DAOException("Tidak dapat membaca tarif. Pastikan MySQL di Laragon berjalan.", e);
        }
    }
}
