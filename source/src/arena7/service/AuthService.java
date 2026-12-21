package arena7.service;

import arena7.dao.DAOException;
import arena7.dao.PenggunaDAO;
import arena7.model.Pengguna;

/** Logika login: validasi input (F4) lalu autentikasi lewat DAO (F1). */
public class AuthService {

    private final PenggunaDAO penggunaDAO;

    public AuthService(PenggunaDAO penggunaDAO) {
        this.penggunaDAO = penggunaDAO;
    }

    public Pengguna login(String username, String sandi)
            throws ValidasiException, AutentikasiException, DAOException {
        String u = username == null ? "" : username.trim();
        String p = sandi == null ? "" : sandi;

        if (u.isEmpty()) {
            throw new ValidasiException("Username wajib diisi.");
        }
        if (p.isEmpty()) {
            throw new ValidasiException("Kata sandi wajib diisi.");
        }
        if (!u.matches("[A-Za-z0-9_.]{3,30}")) {
            throw new ValidasiException("Username 3-30 karakter: huruf, angka, titik, atau garis bawah.");
        }

        Pengguna pengguna = penggunaDAO.autentikasi(u, p);
        if (pengguna == null) {
            throw new AutentikasiException("Username atau kata sandi salah.");
        }
        return pengguna;
    }
}
