package arena7.service;

import arena7.dao.DAOException;
import arena7.dao.PenggunaDAO;
import arena7.util.PasswordUtil;

import java.util.List;

/** Aturan pengelolaan akun petugas dan admin. */
public class PenggunaService {

    private final PenggunaDAO dao;

    public PenggunaService(PenggunaDAO dao) {
        this.dao = dao;
    }

    public List<Object[]> daftar() throws DAOException {
        return dao.daftar();
    }

    public void tambah(String username, String sandi, String nama, String peran)
            throws ValidasiException, DAOException {
        String u = username == null ? "" : username.trim();
        String n = nama == null ? "" : nama.trim();
        if (!u.matches("[A-Za-z0-9_]{4,30}")) {
            throw new ValidasiException("Username 4-30 karakter: huruf, angka, atau garis bawah.");
        }
        if (sandi == null || !sandi.matches("(?=.*[A-Za-z])(?=.*\\d).{8,64}")) {
            throw new ValidasiException("Kata sandi 8-64 karakter, memuat huruf dan angka.");
        }
        if (n.isEmpty() || n.length() > 100) {
            throw new ValidasiException("Nama lengkap wajib diisi, maksimal 100 karakter.");
        }
        if (!"ADMIN".equals(peran) && !"PETUGAS".equals(peran)) {
            throw new ValidasiException("Peran harus ADMIN atau PETUGAS.");
        }
        if (dao.adaUsername(u)) {
            throw new ValidasiException("Username \"" + u + "\" sudah dipakai.");
        }
        String salt = PasswordUtil.buatSalt();
        dao.tambah(u, PasswordUtil.hash(sandi, salt), salt, n, peran);
    }

    public void ubahAktif(int idTarget, boolean aktif, int idSendiri) throws ValidasiException, DAOException {
        if (idTarget == idSendiri) {
            throw new ValidasiException("Akun yang sedang dipakai tidak dapat dinonaktifkan.");
        }
        dao.ubahAktif(idTarget, aktif);
    }
}
