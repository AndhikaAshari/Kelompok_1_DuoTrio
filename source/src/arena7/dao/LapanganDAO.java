package arena7.dao;

import arena7.model.Lapangan;

import java.math.BigDecimal;
import java.util.List;

/** Kontrak akses data lapangan beserta tarifnya. Lapangan tidak dihapus, hanya dinonaktifkan. */
public interface LapanganDAO {

    List<Lapangan> daftarAktif() throws DAOException;

    /** Untuk data master: {Lapangan, hargaSiang, hargaMalam}, termasuk yang nonaktif. */
    List<Object[]> daftarDenganTarif() throws DAOException;

    boolean adaNama(String nama, int kecualiId) throws DAOException;

    /** id 0 = tambah baru. Lapangan dan kedua tarif disimpan dalam satu transaksi. */
    void simpan(Lapangan lapangan, BigDecimal hargaSiang, BigDecimal hargaMalam) throws DAOException;
}
