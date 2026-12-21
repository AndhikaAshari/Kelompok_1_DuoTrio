package arena7.dao;

import arena7.model.Pengguna;

/** Kontrak akses data pengguna. Implementasi JDBC ada di arena7.dao.impl. */
public interface PenggunaDAO {

    /**
     * Memeriksa username dan kata sandi ke basis data.
     * @return Pengguna (Admin/Petugas) bila cocok dan aktif, atau null bila gagal.
     */
    Pengguna autentikasi(String username, String sandi) throws DAOException;
}
