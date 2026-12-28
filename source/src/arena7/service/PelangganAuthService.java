package arena7.service;

import arena7.dao.DAOException;
import arena7.dao.NomorSudahAdaException;
import arena7.dao.PelangganAkunDAO;
import arena7.dao.PelangganDAO;
import arena7.model.AkunPelanggan;
import arena7.util.PasswordUtil;

/** Pendaftaran dan login pelanggan website. Nomor telepon menjadi username. */
public class PelangganAuthService {

    public static final int SANDI_MIN = 8;
    public static final int SANDI_MAKS = 64;

    private final PelangganDAO pelangganDAO;
    private final PelangganAkunDAO akunDAO;

    public PelangganAuthService(PelangganDAO pelangganDAO, PelangganAkunDAO akunDAO) {
        this.pelangganDAO = pelangganDAO;
        this.akunDAO = akunDAO;
    }

    /** Menyeragamkan nomor: "+62 812-3456-789" atau "62812..." menjadi "0812...". */
    public static String normalisasiTelepon(String masukan) {
        String t = masukan == null ? "" : masukan.trim().replaceAll("[\\s\\-().]", "");
        if (t.startsWith("+62")) {
            t = "0" + t.substring(3);
        } else if (t.startsWith("62")) {
            t = "0" + t.substring(2);
        }
        return t;
    }

    public AkunPelanggan daftar(String nama, String noTelepon, String email, String sandi, String konfirmasi)
            throws ValidasiException, DAOException {
        String n = nama == null ? "" : nama.trim();
        String t = normalisasiTelepon(noTelepon);
        String e = email == null ? "" : email.trim();
        String s = sandi == null ? "" : sandi;

        if (n.isEmpty()) {
            throw new ValidasiException("Nama wajib diisi.");
        }
        if (n.length() > 100) {
            throw new ValidasiException("Nama maksimal 100 karakter.");
        }
        if (t.isEmpty()) {
            throw new ValidasiException("Nomor HP wajib diisi.");
        }
        if (!t.matches("0\\d{9,14}")) {
            throw new ValidasiException("Nomor HP harus 10 sampai 15 digit angka, misalnya 081234567890.");
        }
        if (!e.isEmpty() && (e.length() > 100 || !e.matches("[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+"))) {
            throw new ValidasiException("Format email tidak valid, misalnya nama@contoh.com.");
        }
        if (s.isEmpty()) {
            throw new ValidasiException("Kata sandi wajib diisi.");
        }
        if (s.length() < SANDI_MIN || s.length() > SANDI_MAKS) {
            throw new ValidasiException("Kata sandi harus " + SANDI_MIN + " sampai " + SANDI_MAKS + " karakter.");
        }
        if (!s.matches(".*[A-Za-z].*") || !s.matches(".*\\d.*")) {
            throw new ValidasiException("Kata sandi harus memuat huruf dan angka.");
        }
        if (!s.equals(konfirmasi)) {
            throw new ValidasiException("Konfirmasi kata sandi tidak sama.");
        }
        if (pelangganDAO.adaNoTelepon(t)) {
            throw new ValidasiException("Nomor HP sudah terdaftar. Bila Anda pelanggan lama, "
                    + "minta petugas GOR mengaktifkan akun website Anda.");
        }
        String salt = PasswordUtil.buatSalt();
        try {
            return akunDAO.daftar(n, t, e.isEmpty() ? null : e, PasswordUtil.hash(s, salt), salt);
        } catch (NomorSudahAdaException ex) {      // dua pendaftaran bersamaan dengan nomor yang sama
            throw new ValidasiException("Nomor HP sudah terdaftar.");
        }
    }

    public AkunPelanggan login(String noTelepon, String sandi)
            throws ValidasiException, AutentikasiException, DAOException {
        String t = normalisasiTelepon(noTelepon);
        if (t.isEmpty()) {
            throw new ValidasiException("Nomor HP wajib diisi.");
        }
        if (sandi == null || sandi.isEmpty()) {
            throw new ValidasiException("Kata sandi wajib diisi.");
        }
        AkunPelanggan akun = akunDAO.autentikasi(t, sandi);
        if (akun == null) {
            throw new AutentikasiException("Nomor HP atau kata sandi salah.");
        }
        return akun;
    }
}
