package arena7.dao.impl;

import arena7.dao.DAOException;
import arena7.dao.LaporanDAO;
import arena7.util.KoneksiDB;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class LaporanDAOImpl implements LaporanDAO {

    private static final String SQL_ARUS =
            "SELECT y.waktu_bayar, b.kode_booking, l.nama_lapangan, y.jenis, y.nominal FROM pembayaran y "
            + "JOIN booking b ON b.id_booking = y.id_booking JOIN lapangan l ON l.id_lapangan = b.id_lapangan "
            + "WHERE y.waktu_bayar >= ? AND y.waktu_bayar < ? ORDER BY y.waktu_bayar, y.id_pembayaran";

    private static final String SQL_PEMAKAIAN =
            "SELECT l.nama_lapangan, COUNT(d.id_detail), COALESCE(SUM(d.harga), 0) FROM lapangan l "
            + "LEFT JOIN booking b ON b.id_lapangan = l.id_lapangan AND b.status <> 'DIBATALKAN' "
            + "AND b.tanggal_main >= ? AND b.tanggal_main < ? "
            + "LEFT JOIN detail_booking d ON d.id_booking = b.id_booking "
            + "GROUP BY l.id_lapangan, l.nama_lapangan ORDER BY l.nama_lapangan";

    @Override
    public List<Object[]> arusUang(LocalDate dari, LocalDate sampai) throws DAOException {
        return baca(SQL_ARUS, dari, sampai);
    }

    @Override
    public List<Object[]> pemakaianLapangan(LocalDate dari, LocalDate sampai) throws DAOException {
        return baca(SQL_PEMAKAIAN, dari, sampai);
    }

    /** Batas akhir dipakai sebagai "sebelum hari berikutnya" agar seluruh jam pada tanggal akhir ikut. */
    private List<Object[]> baca(String sql, LocalDate dari, LocalDate sampai) throws DAOException {
        try (Connection c = KoneksiDB.buka(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(dari));
            ps.setDate(2, Date.valueOf(sampai.plusDays(1)));
            List<Object[]> hasil = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                int kolom = rs.getMetaData().getColumnCount();
                while (rs.next()) {
                    Object[] baris = new Object[kolom];
                    for (int i = 0; i < kolom; i++) {
                        baris[i] = rs.getObject(i + 1);
                    }
                    hasil.add(baris);
                }
            }
            return hasil;
        } catch (SQLException e) {
            throw new DAOException("Tidak dapat membaca data laporan. Pastikan MySQL di Laragon berjalan.", e);
        }
    }
}
