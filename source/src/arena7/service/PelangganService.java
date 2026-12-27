package arena7.service;

import arena7.dao.DAOException;
import arena7.dao.PelangganDAO;
import arena7.model.Pelanggan;

import java.util.List;

/** Pencarian dan pendaftaran pelanggan baru dengan validasi (F4: wajib, format, batas, duplikasi). */
public class PelangganService {

    private final PelangganDAO pelangganDAO;

    public PelangganService(PelangganDAO pelangganDAO) {
        this.pelangganDAO = pelangganDAO;
    }

    public List<Pelanggan> cari(String kata) throws ValidasiException, DAOException {
        String k = kata == null ? "" : kata.trim();
        if (k.length() > 50) {
            throw new ValidasiException("Kata kunci pencarian pelanggan maksimal 50 karakter.");
        }
        return pelangganDAO.cari(k);
    }

    public Pelanggan tambah(String nama, String noTelepon, String email) throws ValidasiException, DAOException {
        String n = nama == null ? "" : nama.trim();
        String t = noTelepon == null ? "" : noTelepon.trim();
        String e = email == null ? "" : email.trim();

        if (n.isEmpty()) {
            throw new ValidasiException("Nama pelanggan wajib diisi.");
        }
        if (n.length() > 100) {
            throw new ValidasiException("Nama pelanggan maksimal 100 karakter.");
        }
        if (t.isEmpty()) {
            throw new ValidasiException("Nomor telepon wajib diisi.");
        }
        if (!t.matches("0\\d{9,14}")) {
            throw new ValidasiException("Nomor telepon harus 10 sampai 15 digit angka dan diawali 0, misalnya 081234567890.");
        }
        if (!e.isEmpty()) {
            if (e.length() > 100 || !e.matches("[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+")) {
                throw new ValidasiException("Format email tidak valid, misalnya nama@contoh.com.");
            }
        }
        if (pelangganDAO.adaNoTelepon(t)) {
            throw new ValidasiException("Nomor telepon " + t + " sudah terdaftar. Cari pelanggan tersebut di daftar.");
        }
        return pelangganDAO.simpan(new Pelanggan(0, n, t, e.isEmpty() ? null : e));
    }
}
