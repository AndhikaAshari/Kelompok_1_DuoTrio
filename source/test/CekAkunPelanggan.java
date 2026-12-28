import arena7.dao.DAOException;
import arena7.dao.impl.PelangganAkunDAOImpl;
import arena7.dao.impl.PelangganDAOImpl;
import arena7.model.AkunPelanggan;
import arena7.service.AutentikasiException;
import arena7.service.PelangganAuthService;
import arena7.service.ValidasiException;

/**
 * Uji pendaftaran dan login pelanggan terhadap basis data. MENAMBAH 2 pelanggan: impor ulang data_uji.sql setelahnya.
 * Jalankan dari folder source/ : java -cp "out;lib/*" CekAkunPelanggan   (Linux/macOS: ganti ; dengan :)
 */
public class CekAkunPelanggan {
    static int lulus = 0, gagal = 0;
    interface Aksi { Object jalan() throws Exception; }

    static void cek(String nama, boolean ok) {
        System.out.println((ok ? "[LULUS] " : "[GAGAL] ") + nama);
        if (ok) lulus++; else gagal++;
    }
    static String galat(Aksi a, Class<?> jenis) {
        try { a.jalan(); return null; } catch (Exception e) { return jenis.isInstance(e) ? e.getMessage() : "JENIS-LAIN:" + e; }
    }

    public static void main(String[] args) throws Exception {
        PelangganAuthService s = new PelangganAuthService(new PelangganDAOImpl(), new PelangganAkunDAOImpl());
        String m;

        // normalisasi nomor
        cek("Normalisasi +62 812-3456-7890 -> 081234567890", PelangganAuthService.normalisasiTelepon("+62 812-3456-7890").equals("081234567890"));
        cek("Normalisasi 6281234567890 -> 081234567890", PelangganAuthService.normalisasiTelepon("6281234567890").equals("081234567890"));
        cek("Normalisasi nomor biasa tidak berubah", PelangganAuthService.normalisasiTelepon(" 081234567890 ").equals("081234567890"));

        // validasi pendaftaran
        m = galat(() -> s.daftar("", "081234567890", "", "sandi1234", "sandi1234"), ValidasiException.class);
        cek("Nama kosong ditolak: " + m, m != null && m.contains("Nama"));
        m = galat(() -> s.daftar("Gita", "", "", "sandi1234", "sandi1234"), ValidasiException.class);
        cek("HP kosong ditolak: " + m, m != null && m.contains("HP wajib"));
        m = galat(() -> s.daftar("Gita", "12345", "", "sandi1234", "sandi1234"), ValidasiException.class);
        cek("HP format salah ditolak: " + m, m != null && m.contains("10 sampai 15"));
        m = galat(() -> s.daftar("Gita", "081234567890", "bukan-email", "sandi1234", "sandi1234"), ValidasiException.class);
        cek("Email salah ditolak: " + m, m != null && m.contains("email"));
        m = galat(() -> s.daftar("Gita", "081234567890", "", "", ""), ValidasiException.class);
        cek("Sandi kosong ditolak: " + m, m != null && m.contains("wajib"));
        m = galat(() -> s.daftar("Gita", "081234567890", "", "abc12", "abc12"), ValidasiException.class);
        cek("Sandi < 8 karakter ditolak: " + m, m != null && m.contains("8 sampai 64"));
        m = galat(() -> s.daftar("Gita", "081234567890", "", "hurufsaja", "hurufsaja"), ValidasiException.class);
        cek("Sandi tanpa angka ditolak: " + m, m != null && m.contains("huruf dan angka"));
        m = galat(() -> s.daftar("Gita", "081234567890", "", "12345678", "12345678"), ValidasiException.class);
        cek("Sandi tanpa huruf ditolak", m != null && m.contains("huruf dan angka"));
        m = galat(() -> s.daftar("Gita", "081234567890", "", "sandi1234", "beda1234"), ValidasiException.class);
        cek("Konfirmasi tidak sama ditolak: " + m, m != null && m.contains("Konfirmasi"));
        m = galat(() -> s.daftar("Budi Palsu", "081200000001", "", "sandi1234", "sandi1234"), ValidasiException.class);
        cek("HP yang sudah terdaftar ditolak: " + m, m != null && m.contains("sudah terdaftar"));
        m = galat(() -> s.daftar("Budi Palsu", "+6281200000001", "", "sandi1234", "sandi1234"), ValidasiException.class);
        cek("HP terdaftar dalam format +62 juga ditolak", m != null && m.contains("sudah terdaftar"));
        m = galat(() -> s.daftar("Eko Lama", "081200000004", "", "sandi1234", "sandi1234"), ValidasiException.class);
        cek("HP pelanggan lama tanpa akun tidak bisa diklaim: " + m, m != null && m.contains("petugas"));

        // pendaftaran berhasil
        AkunPelanggan baru = s.daftar("  Gita Permata ", "+62 812-3456-7890", "gita@contoh.test", "sandi1234", "sandi1234");
        cek("Daftar berhasil: id>0, nama di-trim, HP dinormalisasi", baru.getIdPelanggan() > 0 && baru.getNama().equals("Gita Permata") && baru.getNoTelepon().equals("081234567890"));
        AkunPelanggan tanpaEmail = s.daftar("Hadi", "081234567891", "", "sandi5678", "sandi5678");
        cek("Daftar tanpa email berhasil", tanpaEmail.getIdPelanggan() > 0);

        // sandi tersimpan sebagai hash
        try (java.sql.Connection c = arena7.util.KoneksiDB.buka();
             java.sql.PreparedStatement ps = c.prepareStatement("SELECT password_hash, salt FROM pelanggan WHERE id_pelanggan = ?")) {
            ps.setInt(1, baru.getIdPelanggan());
            java.sql.ResultSet rs = ps.executeQuery(); rs.next();
            String h = rs.getString(1);
            cek("Sandi tersimpan sebagai hash 64 karakter, bukan teks biasa", h.length() == 64 && !h.contains("sandi1234") && rs.getString(2).length() == 32);
        }

        // login
        AkunPelanggan a = s.login("081234567890", "sandi1234");
        cek("Login akun baru berhasil", a.getIdPelanggan() == baru.getIdPelanggan());
        cek("Login dengan format +62 berhasil", s.login("+6281234567890", "sandi1234").getIdPelanggan() == baru.getIdPelanggan());
        cek("Login akun data uji (Budi) berhasil", s.login("081200000001", "pelanggan123").getNama().equals("Budi Santoso"));
        m = galat(() -> s.login("081234567890", "salahsandi1"), AutentikasiException.class);
        cek("Sandi salah ditolak dengan pesan umum: " + m, m != null && m.contains("salah"));
        m = galat(() -> s.login("089999999999", "sandi1234"), AutentikasiException.class);
        cek("Nomor tidak terdaftar: pesan sama dengan sandi salah", m != null && m.equals("Nomor HP atau kata sandi salah."));
        m = galat(() -> s.login("081200000004", "pelanggan123"), AutentikasiException.class);
        cek("Pelanggan tanpa akun tidak bisa login", m != null && m.contains("salah"));
        m = galat(() -> s.login("", "x"), ValidasiException.class);
        cek("HP kosong saat login ditolak", m != null);
        m = galat(() -> s.login("081234567890", ""), ValidasiException.class);
        cek("Sandi kosong saat login ditolak", m != null);
        m = galat(() -> s.login("081234567890' OR '1'='1", "x"), AutentikasiException.class);
        cek("SQL injection pada HP tidak lolos dan tidak error", m != null && m.contains("salah"));
        m = galat(() -> s.login("081234567890", "' OR '1'='1"), AutentikasiException.class);
        cek("SQL injection pada sandi tidak lolos", m != null && m.contains("salah"));

        System.out.println("\nHasil: " + lulus + " lulus, " + gagal + " gagal");
        if (gagal > 0) System.exit(1);
    }
}
