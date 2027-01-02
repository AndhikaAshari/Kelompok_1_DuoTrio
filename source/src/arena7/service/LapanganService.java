package arena7.service;

import arena7.dao.DAOException;
import arena7.dao.LapanganDAO;
import arena7.model.Lapangan;

import java.math.BigDecimal;
import java.util.List;

public class LapanganService {

    private final LapanganDAO lapanganDAO;

    public LapanganService(LapanganDAO lapanganDAO) {
        this.lapanganDAO = lapanganDAO;
    }

    public List<Lapangan> daftarAktif() throws DAOException {
        return lapanganDAO.daftarAktif();
    }

    public List<Object[]> daftarDenganTarif() throws DAOException {
        return lapanganDAO.daftarDenganTarif();
    }

    public void simpan(int id, String nama, String lantai, boolean aktif, String siang, String malam)
            throws ValidasiException, DAOException {
        String n = nama == null ? "" : nama.trim();
        String l = lantai == null ? "" : lantai.trim();
        if (n.isEmpty() || n.length() > 50) {
            throw new ValidasiException("Nama lapangan wajib diisi, maksimal 50 karakter.");
        }
        if (l.isEmpty() || l.length() > 30) {
            throw new ValidasiException("Jenis lantai wajib diisi, maksimal 30 karakter.");
        }
        BigDecimal hargaSiang = harga(siang, "siang");
        BigDecimal hargaMalam = harga(malam, "malam");
        if (lapanganDAO.adaNama(n, id)) {
            throw new ValidasiException("Nama lapangan \"" + n + "\" sudah dipakai.");
        }
        lapanganDAO.simpan(new Lapangan(id, n, l, aktif), hargaSiang, hargaMalam);
    }

    private BigDecimal harga(String teks, String nama) throws ValidasiException {
        String t = teks == null ? "" : teks.trim();
        if (!t.matches("\\d{4,7}")) {
            throw new ValidasiException("Harga " + nama + " harus angka 1000 sampai 9999999 tanpa titik.");
        }
        return new BigDecimal(t);
    }
}
