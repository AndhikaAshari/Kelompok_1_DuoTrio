package arena7.dao;

import arena7.model.AkunPelanggan;

/** Kontrak akses data akun pelanggan (login website). */
public interface PelangganAkunDAO {

    /**
     * Menyimpan pelanggan baru beserta akunnya (hash dan salt sudah dihitung pemanggil).
     * @throws NomorSudahAdaException bila nomor telepon sudah terdaftar
     */
    AkunPelanggan daftar(String nama, String noTelepon, String email, String passwordHash, String salt)
            throws DAOException;

    /** @return akun bila nomor telepon dan sandi cocok, atau null bila gagal / pelanggan belum punya akun. */
    AkunPelanggan autentikasi(String noTelepon, String sandi) throws DAOException;
}
